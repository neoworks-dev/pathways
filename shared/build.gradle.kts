// The app as a whole, shared by Android and iOS: Koin setup, the navigation
// graph, and the root composable. Platform shells (androidApp, iosApp) only
// start it.
plugins {
    alias(libs.plugins.pathways.kmp.compose)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.location)
            implementation(projects.core.map)
            implementation(projects.core.search)
            implementation(projects.core.routing)
            implementation(projects.feature.map)
            implementation(projects.feature.regions)
            implementation(projects.feature.search)
            implementation(projects.feature.navigation)
            implementation(libs.cmp.navigation.compose)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}
