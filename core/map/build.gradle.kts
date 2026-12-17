plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.data)
            implementation(libs.maplibre.compose)
        }
        commonTest.dependencies {
            implementation(libs.okio.fakefilesystem)
        }
    }
}

compose.resources {
    packageOfResClass = "dev.neoworks.pathways.core.map.resources"
    publicResClass = false
}
