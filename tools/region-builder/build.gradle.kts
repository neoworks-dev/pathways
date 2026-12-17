// Command-line tool that turns an OpenStreetMap extract into a Pathways region
// package (map tiles, search index, routing graph) and writes the catalog.
// See docs/REGION_PACKAGES.md and tools/region-builder/README.md.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.spotless)
    application
}

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
}

application {
    mainClass.set("dev.neoworks.pathways.tools.regionbuilder.MainKt")
    // Importing a region into GraphHopper needs heap: about 1 GB per 100 MB of .osm.pbf.
    applicationDefaultJvmArgs = listOf("-Xmx6g")
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}

dependencies {
    implementation(projects.core.model)
    // The routing graph is built by the code that reads it in the app.
    implementation(projects.core.routingGraphhopper)
    implementation(libs.graphhopper.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.clikt)
    implementation(libs.sqlite.jdbc)
    runtimeOnly(libs.slf4j.simple)

    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test {
    // Integration tests read the region built by the walkthrough in README.md, if there is one.
    systemProperty("regionBuilder.workDir", layout.projectDirectory.dir("work").asFile.absolutePath)
}
