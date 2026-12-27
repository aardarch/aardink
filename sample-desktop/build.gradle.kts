import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Desktop harness for the editor. Not published, not in the ABI gate — this exists so the
// JVM target can be exercised interactively, which is the fastest loop for the keyboard
// shortcuts and scrollbars that only appear off Android.

val jvmVersionInt =
    libs.versions.jvm
        .get()
        .toInt()

plugins {
    alias(libs.plugins.plugin.kotlin.multiplatform)
    alias(libs.plugins.plugin.compose.multiplatform)
    alias(libs.plugins.plugin.kotlin.compose)
    alias(libs.plugins.plugin.spotless)
}

kotlin {
    jvmToolchain(jvmVersionInt)

    jvm()

    sourceSets {
        // The Android sample's texts and Material colours, for captureScreenshots: plain common
        // Kotlin, shared as source because :sample is an Android application.
        jvmMain {
            kotlin.srcDir("../sample/src/main/java/com/aardarch/aardink/sample/samples")
            kotlin.srcDir("../sample/src/main/java/com/aardarch/aardink/sample/theme")
        }
        jvmMain.dependencies {
            implementation(project(":editor"))
            implementation(project(":languages"))
            implementation(compose.desktop.currentOs)
            // CodeEditorState defaults its scope to Dispatchers.Main, which on the JVM has no
            // implementation until a UI dispatcher is on the classpath. Without this the app
            // throws on the first editor construction. Downstream desktop consumers need the
            // same dependency; see CodeEditorState's KDoc and the README.
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.aardarch.aardink.sampledesktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AardinkSample"
            packageVersion = "1.0.0"
        }
    }
}

// The wide (16:9) screenshots of scripts/capture-screenshots.ps1. In the web's bundled font, so they
// look like the browser's editor and do not depend on the fonts of the machine that records them.
tasks.register<JavaExec>("captureScreenshots") {
    group = "verification"
    description = "Renders the desktop editor, wide, for every language and theme into screenshots/desktop-*.png."
    val main = kotlin.jvm().compilations.getByName("main")
    classpath(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass = "com.aardarch.aardink.sampledesktop.CaptureScreenshotsKt"
    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(jvmVersionInt) }
    maxHeapSize = "2g"
    args(
        rootProject.file("screenshots").path,
        rootProject.file("editor-web/src/wasmJsMain/composeResources/font/jetbrains_mono_regular.ttf").path,
    )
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
