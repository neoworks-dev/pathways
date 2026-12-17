plugins {
    alias(libs.plugins.pathways.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.data)
            implementation(libs.androidx.sqlite.bundled)
        }
        // The Android build of the SQLite driver only contains ARM/x86 libraries, which the
        // host JVM running unit tests cannot load: tests use the desktop build of the same driver.
        getByName("androidUnitTest").dependencies {
            implementation(libs.androidx.sqlite.bundled.jvm)
        }
    }
}
