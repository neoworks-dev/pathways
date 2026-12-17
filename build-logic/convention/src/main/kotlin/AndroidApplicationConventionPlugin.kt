import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/** The Android app shell (`:androidApp`). */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.android")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        applyFormatting()

        extensions.configure<KotlinAndroidProjectExtension> {
            jvmToolchain(versionInt("jvm-toolchain"))
        }

        extensions.configure<ApplicationExtension> {
            compileSdk = versionInt("android-compile-sdk")
            defaultConfig {
                minSdk = versionInt("android-min-sdk")
                targetSdk = versionInt("android-target-sdk")
            }
            compileOptions {
                // GraphHopper uses java.time and other APIs newer than minSdk.
                isCoreLibraryDesugaringEnabled = true
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
            buildFeatures {
                compose = true
            }
            packaging {
                resources.excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE*,NOTICE*,DEPENDENCIES,INDEX.LIST}"
            }
        }

        dependencies {
            add("coreLibraryDesugaring", library("desugar-jdk-libs"))
        }
    }
}
