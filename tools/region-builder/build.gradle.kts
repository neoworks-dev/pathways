// Command-line tool that turns an OpenStreetMap extract into a Pathways region
// package (map tiles, search index, routing graph) and writes the catalog.
// See docs/REGION_PACKAGES.md.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
}

application {
    mainClass.set("dev.neoworks.pathways.tools.regionbuilder.MainKt")
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.graphhopper.core)
    testImplementation(kotlin("test"))
}
