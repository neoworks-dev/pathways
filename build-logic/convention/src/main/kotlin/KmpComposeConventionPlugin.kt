import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A [KmpLibraryConventionPlugin] library with Compose UI, ViewModels, Koin and the
 * Neoworks design system. Every `feature:*` module and `core:map` use this.
 */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("pathways.kmp.library")
        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        // Navigation routes are @Serializable classes.
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(library("kotlinx-serialization-json"))
                implementation(library("neoworks-ui"))
                implementation(library("compose-runtime"))
                implementation(library("compose-foundation"))
                implementation(library("compose-ui"))
                implementation(library("compose-components-resources"))
                implementation(library("cmp-lifecycle-viewmodel-compose"))
                implementation(library("cmp-lifecycle-runtime-compose"))
                implementation(library("koin-compose"))
                implementation(library("koin-compose-viewmodel"))
            }
        }
    }
}
