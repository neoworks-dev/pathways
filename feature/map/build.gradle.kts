plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation(projects.core.map)
            implementation(projects.core.location)
            implementation(projects.core.search)
            implementation(libs.cmp.navigation.compose)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.neoworks.pathways.feature.map.resources"
    publicResClass = false
}
