plugins {
    alias(libs.plugins.pathways.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.data)
        }
        androidMain.dependencies {
            implementation(projects.core.routingGraphhopper)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

// Android has no javax.xml.stream, and GraphHopper's XML (GPX) export is not used.
configurations.matching { it.name.startsWith("android") || it.name.contains("Android") }.configureEach {
    exclude(group = "com.fasterxml.jackson.dataformat", module = "jackson-dataformat-xml")
    exclude(group = "com.fasterxml.woodstox", module = "woodstox-core")
    exclude(group = "org.codehaus.woodstox", module = "stax2-api")
}
