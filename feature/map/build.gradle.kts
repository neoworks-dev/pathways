plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.map)
            implementation(projects.core.location)
            implementation(libs.cmp.navigation.compose)
        }
    }
}
