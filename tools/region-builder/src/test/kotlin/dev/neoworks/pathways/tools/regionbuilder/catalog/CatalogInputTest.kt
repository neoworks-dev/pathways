package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.map.PmtilesHeader
import dev.neoworks.pathways.tools.regionbuilder.temporaryDirectory
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Failures of the files the catalog step reads must say what is wrong and what to do. */
class CatalogInputTest {
    private val directory = temporaryDirectory()

    @Test
    fun `reads names and extents from regions json`() {
        val file = File(directory, "regions.json").apply {
            writeText(
                """[{"id": "europe", "name": "Europa"}, {"id": "europe/germany", "name": "Deutschland", "bbox": [5.8, 47.2, 15.1, 55.1]}]""",
            )
        }

        val names = RegionNames.load(file)

        assertEquals("Europa", names.nameOf(RegionId("europe")))
        assertEquals(15.1, assertNotNull(names.boundsOf(RegionId("europe/germany"))).east)
        assertNull(names.boundsOf(RegionId("europe")))
    }

    @Test
    fun `a malformed regions file is reported with its path`() {
        val file = File(directory, "bad.json").apply { writeText("""[{"id": "Not A Region", "name": "x"}]""") }

        val failure = assertFailsWith<BuildFailure> { RegionNames.load(file) }

        assertTrue(file.path in failure.message.orEmpty())
    }

    @Test
    fun `scanning an empty folder tells the user to build first`() {
        val failure = assertFailsWith<BuildFailure> { PackageScanner.scan(directory) }

        assertTrue("build" in failure.message.orEmpty())
    }

    @Test
    fun `scanning notices a package whose file is missing`() {
        val package1 = File(directory, "a/b/2026-12-01").apply { mkdirs() }
        File(package1, "region.json").writeText(
            """
            {"id": "a/b", "name": "B", "bbox": [0, 0, 1, 1], "package": {"version": "2026-12-01",
              "files": [{"kind": "map", "url": "a/b/2026-12-01/map.pmtiles", "sizeBytes": 5, "sha256": "00"}]}}
            """.trimIndent(),
        )

        val failure = assertFailsWith<BuildFailure> { PackageScanner.scan(directory) }

        assertTrue("map.pmtiles" in failure.message.orEmpty())
    }

    @Test
    fun `a file that is not PMTiles is rejected`() {
        val file = File(directory, "map.pmtiles").apply { writeBytes(ByteArray(200)) }

        assertFailsWith<BuildFailure> { PmtilesHeader.read(file) }
    }
}
