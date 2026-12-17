plugins {
    alias(libs.plugins.pathways.kmp.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    // Also published for the JVM so tools/region-builder writes the exact catalog
    // types the app reads.
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }
    }
}
