plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.search)
            implementation(projects.core.location)
            implementation(libs.cmp.navigation.compose)
        }
    }
}
