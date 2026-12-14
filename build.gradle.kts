plugins {
    alias(libs.plugins.plugin.android.application) apply false
    alias(libs.plugins.plugin.android.test) apply false
    alias(libs.plugins.plugin.baselineprofile) apply false
    alias(libs.plugins.plugin.kotlin.compose) apply false
    alias(libs.plugins.plugin.kotlin.serialization) apply false
    alias(libs.plugins.plugin.kotlin.multiplatform) apply false
    alias(libs.plugins.plugin.android.kmp.library) apply false
    alias(libs.plugins.plugin.compose.multiplatform) apply false
    alias(libs.plugins.plugin.dokka) apply false
    alias(libs.plugins.plugin.spotless) apply false
    alias(libs.plugins.plugin.vanniktech.maven.publish) apply false
    alias(libs.plugins.plugin.roborazzi) apply false
}

/** The published Kotlin Multiplatform libraries. */
val publishedLibraries = listOf(":editor", ":languages", ":languages-lsp", ":editor-web")

tasks.register("dokkaAll") {
    group = "documentation"
    description = "Generates Dokka HTML documentation for all published modules."
    dependsOn(publishedLibraries.map { "$it:dokkaGenerateHtml" })
}

// `dokkaAllGfm` is gone along with the Markdown format it drove. Dokka 2's Gradle plugin does
// not support the GFM output format: the gfm-plugin dependency resolves and the task reports
// success, but it emits zero files (verified at Dokka 2.2.0). release.yml bundles the HTML
// output instead. See buildSrc/src/main/kotlin/aardink.dokka.gradle.kts.

// The build is free of warnings, and -Paardink.werror=true (or AARDINK_WERROR=true) keeps it so: CI and pre-push set it,
// making every Kotlin warning an error and failing Dokka on an unresolved link. Release and canary
// builds leave it off: a release must not fail on a warning, and a canary exists to meet new ones.
val warningsAsErrors = providers.gradleProperty("aardink.werror").orElse(providers.environmentVariable("AARDINK_WERROR"))
if (warningsAsErrors.orNull.toBoolean()) {
    subprojects {
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
            compilerOptions.allWarningsAsErrors.set(true)
        }
        plugins.withId("org.jetbrains.dokka") {
            extensions.configure<org.jetbrains.dokka.gradle.DokkaExtension> {
                dokkaPublications.configureEach { failOnWarning.set(true) }
            }
        }
    }
}

tasks.register("checkAbiAll") {
    group = "verification"
    description = "Checks the public ABI of all published modules against the committed dumps."
    dependsOn(publishedLibraries.map { "$it:checkKotlinAbi" })
}

tasks.register("updateAbiAll") {
    group = "verification"
    description = "Rewrites the committed public ABI dumps for all published modules."
    dependsOn(publishedLibraries.map { "$it:updateKotlinAbi" })
}
