plugins {
    alias(libs.plugins.pathways.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.kotlinx.coroutines.core)
            api(libs.okio)
            api(libs.koin.core)
        }
    }
}
