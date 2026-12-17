plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

compose.resources {
    publicResClass = false
    packageOfResClass = "dev.neoworks.pathways.feature.regions.resources"
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(libs.cmp.navigation.compose)
            implementation(libs.compose.ui.backhandler)
        }
    }
}
