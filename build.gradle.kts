// The floors in gradle/libs.versions.toml, for the plugins' own classpath (AGP's dependencies).
buildscript {
    dependencies {
        constraints {
            libs.bundles.floors.get().forEach { classpath(it) }
        }
    }
}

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

// The same floors in every project, for AGP's lint tool, the Kotlin plugin's Bouncy Castle and
// :sample-benchmark's classpaths. A resolution rule, not constraints: many of these
// configurations take no declarations, and a rule changes only what a build resolves, never a
// library's published metadata. It raises a request below its floor ("33.4.0-jre" to
// "33.8.0-jre") and leaves a newer one as it is. Numbers are compared up to any suffix; a request
// that is not plain numbers (a range, or no version) is left alone.
val floors: Map<String, String> =
    libs.bundles.floors.get().associate { it.module.toString() to it.versionConstraint.requiredVersion }
allprojects {
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            val floor = floors[requested.module.toString()] ?: return@eachDependency
            val asked = requested.version?.substringBefore('-')?.split('.')
                ?.map { it.toIntOrNull() ?: return@eachDependency } ?: return@eachDependency
            val least = floor.substringBefore('-').split('.').map { it.toInt() }
            val difference = (0 until maxOf(asked.size, least.size))
                .map { asked.getOrElse(it) { 0 } - least.getOrElse(it) { 0 } }
                .firstOrNull { it != 0 }
            if (difference != null && difference < 0) {
                useVersion(floor)
                because("the floor in gradle/libs.versions.toml")
            }
        }
    }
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

// The committed dumps against the last release's tag, which checkAbiAll cannot see. Needs node and the tags.
tasks.register<Exec>("checkAbiAgainstRelease") {
    group = "verification"
    description = "Fails on a stable public symbol that is gone or changed since the last release without a deprecation."
    commandLine("node", "tools/abi/check-release.mjs")
}

tasks.register("updateAbiAll") {
    group = "verification"
    description = "Rewrites the committed public ABI dumps for all published modules."
    dependsOn(publishedLibraries.map { "$it:updateKotlinAbi" })
}
