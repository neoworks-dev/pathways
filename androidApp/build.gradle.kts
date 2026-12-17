plugins {
    alias(libs.plugins.pathways.android.application)
}

// Which region catalog this build talks to: -Ppathways.catalogUrl=https://… or the same line in
// ~/.gradle/gradle.properties. Empty means the app's built-in default (DEFAULT_CATALOG_URL in shared).
val catalogUrl = providers.gradleProperty("pathways.catalogUrl").orElse("")

android {
    namespace = "dev.neoworks.pathways.android"
    defaultConfig {
        applicationId = "dev.neoworks.pathways"
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "CATALOG_URL", "\"${catalogUrl.get()}\"")
    }
    buildFeatures {
        buildConfig = true
    }
    // Release signing comes from Gradle properties (e.g. ~/.gradle/gradle.properties),
    // never from the repository:
    //   pathways.signing.storeFile, .storePassword, .keyAlias, .keyPassword
    // Without them, release builds are unsigned.
    val releaseSigning = providers.gradleProperty("pathways.signing.storeFile").orNull?.let { storePath ->
        signingConfigs.create("release") {
            storeFile = file(storePath)
            storePassword = providers.gradleProperty("pathways.signing.storePassword").get()
            keyAlias = providers.gradleProperty("pathways.signing.keyAlias").get()
            keyPassword = providers.gradleProperty("pathways.signing.keyPassword").get()
        }
    }

    buildTypes {
        release {
            signingConfig = releaseSigning
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(projects.shared)
    implementation(projects.core.common)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.workmanager)
}
