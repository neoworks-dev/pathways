plugins {
    alias(libs.plugins.pathways.android.application)
}

android {
    namespace = "dev.neoworks.pathways.android"
    defaultConfig {
        applicationId = "dev.neoworks.pathways"
        versionCode = 1
        versionName = "0.1.0"
    }
    packaging {
        // GraphHopper resources the app never reads (graphs are built by tools/region-builder, with
        // country rules, elevation and max-speed estimation off): about 1.7 MB. What the app does read
        // (translations, map.geo.json beside LandmarkStorage) stays; see proguard-rules.pro.
        resources.excludes += listOf(
            "com/graphhopper/countries/**",
            "com/graphhopper/custom_models/**",
            "com/graphhopper/reader/dem/**",
            "com/graphhopper/routing/util/legal_default_speeds.json",
        )
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
}
