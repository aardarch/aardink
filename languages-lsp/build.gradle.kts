import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinMultiplatform
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import java.net.URI

// Set before the plugins block below applies com.vanniktech.maven.publish — see the note in
// editor/build.gradle.kts for why.
group = "com.aardarch"
version = providers.gradleProperty("VERSION_NAME").get()

val jvmVersionInt =
    libs.versions.jvm
        .get()
        .toInt()

plugins {
    alias(libs.plugins.plugin.kotlin.multiplatform)
    alias(libs.plugins.plugin.android.kmp.library)
    // Not for any @Composable code of its own — see the matching comment in
    // languages/build.gradle.kts; this module's wasmJs test binary transitively links
    // :editor's Compose/Skiko runtime through api(project(":editor")).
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

    // Aardink's own modules use each other's unstable API (docs/API_STABILITY.md); a host opts in itself.
    compilerOptions {
        optIn.add("com.aardarch.aardink.ExperimentalAardinkApi")
        optIn.add("com.aardarch.aardink.InternalAardinkApi")
    }

    android {
        namespace = "com.aardarch.aardink.languages.lsp"
        compileSdk {
            version = release(37) { minorApiLevel = 1 }
        }
        minSdk = 26
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        // See editor/build.gradle.kts's matching comment.
        binaries.executable()
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        // StreamLspTransport (java.io Input/OutputStream) and its test are JVM/Android only;
        // the default hierarchy template doesn't create a shared set for exactly that pair.
        val jvmAndAndroidMain = create("jvmAndAndroidMain") { dependsOn(commonMain.get()) }
        val jvmAndAndroidTest = create("jvmAndAndroidTest") { dependsOn(commonTest.get()) }
        jvmMain.get().dependsOn(jvmAndAndroidMain)
        androidMain.get().dependsOn(jvmAndAndroidMain)
        jvmTest.get().dependsOn(jvmAndAndroidTest)

        commonMain.dependencies {
            // JsonElement is part of LspClient's public API, hence `api` rather than
            // `implementation`. This module needs no Compose of its own: it only uses the editor's
            // `core` types, and those that hold Compose state (CodeEditorState) come through here.
            api(project(":editor"))
            api(libs.kotlinx.serialization.json)
            // CoroutineScope is in LspClient's constructor signature — likewise `api`.
            api(libs.kotlinx.coroutines.core)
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
// document" -- which is also why every module shipped an empty javadoc jar. Resolving Dokka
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

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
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
    coordinates(artifactId = "aardink-languages-lsp")

    configure(
        KotlinMultiplatform(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources(),
        ),
    )
    publishToMavenCentral(automaticRelease = true)
    if (signForMavenCentral) signAllPublications()

    pom {
        name.set("Aardink Languages LSP")
        description.set(
            "Language Server Protocol bridge module for Aardink code editor: " +
                "provides LspClient and LspLanguageService adapter to connect to standard LSP servers.",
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
