plugins {
    alias(libs.plugins.pathways.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.data)
        }
    }
}
