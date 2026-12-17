package dev.neoworks.pathways.core.data.catalog

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Keeps docs/sample-catalog.json valid against the schema the app reads. Runs on the JVM, where the docs folder is reachable. */
class SampleCatalogTest {
    // Gradle runs unit tests with the module directory as working directory.
    private val sample = File("../../docs/sample-catalog.json")

    @Test
    fun `the sample catalog parses and its urls resolve`() {
        val catalog = CatalogParser().parse(sample.readText(), "https://maps.example.org/pathways/catalog.json").getOrThrow()

        assertEquals(7, catalog.regions.size)
        val packaged = catalog.regions.filter { it.regionPackage != null }
        assertEquals(listOf("europe/germany/bremen", "europe/germany/hamburg", "europe/liechtenstein"), packaged.map { it.id.value })
        assertTrue(
            packaged.flatMap {
                it.regionPackage?.files.orEmpty()
            }.all { it.url.startsWith("https://maps.example.org/pathways/europe/") },
        )
    }

    @Test
    fun `every region's parent is in the catalog`() {
        val catalog = CatalogParser().parse(sample.readText(), "https://maps.example.org/catalog.json").getOrThrow()
        val ids = catalog.regions.map { it.id }.toSet()

        assertTrue(catalog.regions.all { it.parentId == null || it.parentId in ids })
    }
}
