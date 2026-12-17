// GraphHopper routing as plain JVM code, shared by the Android app (through core:routing) and
// tools/region-builder, so graphs are built with exactly the code that reads them. It cannot be a
// Kotlin Multiplatform module because the builder is a plain JVM project.
// Depends on core:model only (the one core module with a JVM target).
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.spotless)
}

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}

dependencies {
    api(projects.core.model)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.graphhopper.core)

    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
}
