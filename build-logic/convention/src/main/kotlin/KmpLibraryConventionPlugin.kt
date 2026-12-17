import com.android.build.gradle.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A Kotlin Multiplatform library for Android and iOS.
 *
 * The Android namespace is derived from the project path:
 * `:core:data` becomes `dev.neoworks.pathways.core.data`.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.library")
        applyFormatting()

        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(versionInt("jvm-toolchain"))
            androidTarget()
            iosArm64()
            iosSimulatorArm64()

            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }

            sourceSets.getByName("commonTest").dependencies {
                implementation(kotlin("test"))
                implementation(library("kotlinx-coroutines-test"))
            }
        }

        extensions.configure<LibraryExtension> {
            namespace = pathwaysNamespace()
            compileSdk = versionInt("android-compile-sdk")
            defaultConfig {
                minSdk = versionInt("android-min-sdk")
            }
        }
    }
}
