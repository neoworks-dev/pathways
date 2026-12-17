plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
}

dependencies {
    compileOnly(libs.gradle.plugin.kotlin)
    compileOnly(libs.gradle.plugin.compose)
    compileOnly(libs.gradle.plugin.compose.compiler)
    compileOnly(libs.gradle.plugin.android)
    compileOnly(libs.gradle.plugin.serialization)
    implementation(libs.gradle.plugin.spotless)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "pathways.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "pathways.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("androidApplication") {
            id = "pathways.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
    }
}
