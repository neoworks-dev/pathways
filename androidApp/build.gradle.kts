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
