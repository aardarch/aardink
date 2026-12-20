import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import java.net.URI

// Set before the plugins block below applies com.vanniktech.maven.publish, which auto-detects
// and locks group/version as soon as it sees org.jetbrains.kotlin.multiplatform applied — an
// explicit `coordinates(groupId = ..., version = ...)` call later in this file is too late.
group = "com.aardarch"
version = providers.gradleProperty("VERSION_NAME").get()

val jvmVersionInt =
    libs.versions.jvm
        .get()
        .toInt()

plugins {
    alias(libs.plugins.plugin.kotlin.multiplatform)
    alias(libs.plugins.plugin.android.kmp.library)
    alias(libs.plugins.plugin.compose.multiplatform)
    alias(libs.plugins.plugin.kotlin.compose)
    alias(libs.plugins.plugin.kotlin.serialization)
    alias(libs.plugins.plugin.dokka)
    alias(libs.plugins.plugin.spotless)
    alias(libs.plugins.plugin.vanniktech.maven.publish)
    signing
}

kotlin {
    jvmToolchain(jvmVersionInt)
    explicitApi()

    // The expect/actual classes under platform/ (EditorDispatchers, PlatformInfo, ...) are Beta
    // (KT-61573); the compiler says so at every one unless told it is known.
    compilerOptions {
        // Aardink's own modules use each other's unstable API (docs/API_STABILITY.md); a host opts in itself.
        optIn.add("com.aardarch.aardink.ExperimentalAardinkApi")
        optIn.add("com.aardarch.aardink.InternalAardinkApi")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "com.aardarch.aardink"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        // The published artifact is the klib, not an app — but Compose Multiplatform's own
        // wasmJsBrowserTest check requires a bundled executable (with the Skiko runtime) to run
        // ANY test in the browser, even these plain kotlin.test unit tests that never touch
        // Compose UI. See https://youtrack.jetbrains.com/issue/CMP-4906.
        binaries.executable()
    }

    // `skikoMain` is shared by the targets Compose draws with Skiko (desktop JVM and wasmJs). The
    // editor's own text-input request lives there: Compose's skiko `PlatformTextInputMethodRequest`
    // is one interface for both, different from Android's.
    applyDefaultHierarchyTemplate {
        common {
            group("skiko") {
                withJvm()
                withWasmJs()
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.mp.runtime)
            api(libs.compose.mp.foundation)
            api(libs.compose.mp.material3)
            api(libs.compose.mp.ui)
            implementation(libs.kotlinx.coroutines.core)
            // The only non-Compose runtime dependency in :editor — EditorThemeParser.kt uses it
            // instead of the Android-only org.json, so the module compiles as common Kotlin.
            // See AGENTS.md.
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        named("jvmTest") {
            dependencies {
                implementation(libs.kotlin.test.junit5)
                runtimeOnly(libs.junit.jupiter.engine)
                runtimeOnly(libs.junit.platform.launcher)
                // Compose UI tests run on the desktop target: runComposeUiTest needs a real
                // renderer, and the JVM one is the only headless-capable target here.
                implementation(libs.compose.mp.ui.test)
                implementation(compose.desktop.currentOs)
                // CodeEditorState defaults its scope to Dispatchers.Main, which the JVM
                // has no implementation for until a UI dispatcher is on the classpath --
                // the same requirement desktop consumers have. Without it every UI test
                // fails with "Dispatchers.Main was accessed when the platform dispatcher
                // was absent".
                implementation(libs.kotlinx.coroutines.swing)
                // The real tokenizers, for what the editor does to their scan caches: this
                // module's fakes have none. Test only: :languages depends on :editor, not back.
                implementation(project(":languages"))
                // The real adapter and the real layout together, in the order the editor calls
                // it: a fake service here passes whatever the adapter does.
                implementation(project(":languages-lsp"))
            }
        }
    }

    // ABI validation (Kotlin 2.4 built-in, replacing the binary-compatibility-validator
    // plugin that never worked on this repo's Android modules). Dumps live in `api/`;
    // `checkLegacyAbi` gates CI and `updateLegacyAbi` refreshes them. Every PR through to
    // 0.5.0 must show a purely additive diff.
    //
    // Configured here rather than in a shared convention plugin: buildSrc would need the
    // Kotlin Gradle Plugin on its classpath for typed access to this extension, and that
    // makes Gradle reject each module's own versioned
    // `alias(libs.plugins.plugin.kotlin.multiplatform)` with "already on the classpath with
    // an unknown version". It is the same collision that keeps AGP off buildSrc (see
    // the Dokka note below).
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation { }
}

// ── API documentation ─────────────────────────────────────────────────────────
// Dokka is applied per-module rather than through a buildSrc convention plugin. A
// precompiled script plugin in buildSrc is loaded by a parent classloader that cannot see
// plugins resolved through a module's own `plugins {}` block, so Dokka applied from there
// could not find KotlinBasePlugin, registered no source sets, and generated "Nothing to
// document" — which is also why every module shipped an empty javadoc jar. Resolving Dokka
// and the Kotlin plugin through the same root `plugins {}` block is what Dokka's own
// diagnostic recommends.
dokka {
    dokkaSourceSets.configureEach {
        // Turn resolved external references into hyperlinks.
        externalDocumentationLinks.register("androidx") {
            url.set(URI("https://developer.android.com/reference/kotlin/"))
            packageListUrl.set(URI("https://developer.android.com/reference/kotlin/androidx/package-list"))
        }
        externalDocumentationLinks.register("coroutines") {
            url.set(URI("https://kotlinlang.org/api/kotlinx.coroutines/"))
        }
    }
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // Screenshots from EditorViewUiTest, for looking at the renderer while working on it:
    // -Paardink.viewShots=<directory>.
    providers.gradleProperty("aardink.viewShots").orNull?.let { systemProperty("aardink.viewShots", it) }
}

// The JVM performance gate (docs/AARDINK_ROADMAP.md §8.4): tests tagged `perf` run on their own,
// never inside jvmTest, where they would time a machine busy with every other test.
tasks.named<Test>("jvmTest") {
    useJUnitPlatform { excludeTags("perf") }
}

tasks.register<Test>("jvmPerfTest") {
    group = "verification"
    description = "Runs the JVM performance gate on the reference document; writes build/perf-jvm.json."
    val jvmTest = tasks.named<Test>("jvmTest").get()
    testClassesDirs = jvmTest.testClassesDirs
    classpath = jvmTest.classpath
    useJUnitPlatform { includeTags("perf") }
    maxHeapSize = "2g"
    systemProperty(
        "aardink.perfOut",
        layout.buildDirectory
            .file("perf-jvm.json")
            .get()
            .asFile.path,
    )
    testLogging { showStandardStreams = true }
    outputs.upToDateWhen { false }
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint().editorConfigOverride(
            mapOf(
                "ktlint_standard_function-naming" to "disabled",
                "ktlint_standard_no-wildcard-imports" to "disabled",
                "ktlint_standard_no-empty-file" to "disabled",
            ),
        )
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}

// ── Publishing ────────────────────────────────────────────────────────────────

// Only Maven Central needs signatures: publishToMavenLocal (the consumer smoke test) runs
// unsigned, so it works without the release key. A bare publish also reaches Central.
val signForMavenCentral =
    gradle.startParameter.taskNames.any {
        "MavenCentral" in it || it.substringAfterLast(':') == "publish"
    }

if (signForMavenCentral && providers.gradleProperty("signingInMemoryKey").orNull == null) {
    signing {
        useGpgCmd()
    }
}

mavenPublishing {
    coordinates(artifactId = "aardink")

    configure(
        KotlinMultiplatform(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources(),
        ),
    )
    publishToMavenCentral(automaticRelease = true)
    if (signForMavenCentral) signAllPublications()

    pom {
        name.set("Aardink")
        description.set(
            "A Compose Multiplatform-native code editor: incremental tokenization, " +
                "LSP-lite language services, code folding, find/replace, and rich gutter annotations.",
        )
        url.set("https://github.com/aardarch/aardink")
        licenses {
            license {
                name.set("Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("aardarch")
                name.set("Aardarch")
                email.set("editor@aardarch.com")
                url.set("https://aardarch.com")
            }
        }
        scm {
            connection.set("scm:git:github.com/aardarch/aardink.git")
            developerConnection.set("scm:git:ssh://github.com/aardarch/aardink.git")
            url.set("https://github.com/aardarch/aardink/tree/main")
        }
    }
}
