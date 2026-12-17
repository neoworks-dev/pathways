plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.routing)
            implementation(projects.core.map)
            implementation(projects.core.location)
            implementation(libs.cmp.navigation.compose)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.neoworks.pathways.feature.navigation.resources"
    publicResClass = false
}
