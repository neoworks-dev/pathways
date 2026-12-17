package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.PackageFile
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RegionPackage
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class CatalogAssemblerTest {
    private val now = Instant.parse("2026-12-01T04:00:00Z")

    private fun packaged(id: String, bounds: BoundingBox, name: String = id.substringAfterLast('/')) = CatalogRegion(
        id = RegionId(id),
        name = name,
        bounds = bounds,
        regionPackage = RegionPackage(LocalDate(2026, 12, 1), listOf(PackageFile(PackageFileKind.Map, "$id/map.pmtiles", 1, "00"))),
    )

    private val bremen = packaged("europe/germany/bremen", BoundingBox(8.48, 53.01, 8.99, 53.61), "Bremen")
    private val hamburg = packaged("europe/germany/hamburg", BoundingBox(9.7, 53.4, 10.3, 53.75), "Hamburg")
    private val paris = packaged("europe/france/ile-de-france", BoundingBox(1.4, 48.1, 3.6, 49.3), "Île-de-France")

    private fun assemble(vararg regions: CatalogRegion, names: RegionNames = RegionNames()): RegionCatalog =
        CatalogAssembler.assemble(regions.toList(), names, now)

    private fun RegionCatalog.region(id: String) = regions.firstOrNull { it.id.value == id }

    @Test
    fun `adds grouping nodes for every ancestor`() {
        val catalog = assemble(bremen)

        assertEquals(listOf("europe", "europe/germany", "europe/germany/bremen"), catalog.regions.map { it.id.value })
        assertNull(catalog.region("europe")?.regionPackage)
        assertNull(catalog.region("europe/germany")?.regionPackage)
        assertNotNull(catalog.region("europe/germany/bremen")?.regionPackage)
    }

    @Test
    fun `a grouping node spans everything below it`() {
        val catalog = assemble(bremen, hamburg, paris)

        assertEquals(BoundingBox(8.48, 53.01, 10.3, 53.75), catalog.region("europe/germany")?.bounds)
        assertEquals(BoundingBox(1.4, 48.1, 10.3, 53.75), catalog.region("europe")?.bounds)
    }

    @Test
    fun `grouping nodes are named after their ids unless configured`() {
        val names = RegionNames(listOf(RegionNameEntry(RegionId("europe"), "Europa")))
        val catalog = assemble(bremen, paris, names = names)

        assertEquals("Europa", catalog.region("europe")?.name)
        assertEquals("Germany", catalog.region("europe/germany")?.name)
    }

    @Test
    fun `a configured extent replaces the union`() {
        val extent = BoundingBox(5.8, 47.2, 15.1, 55.1)
        val names = RegionNames(listOf(RegionNameEntry(RegionId("europe/germany"), "Deutschland", extent)))

        val catalog = assemble(bremen, hamburg, names = names)

        assertEquals(extent, catalog.region("europe/germany")?.bounds)
        assertEquals("Deutschland", catalog.region("europe/germany")?.name)
    }

    @Test
    fun `a configured name wins over the built one`() {
        val names = RegionNames(listOf(RegionNameEntry(RegionId("europe/germany/bremen"), "Freie Hansestadt Bremen")))

        assertEquals("Freie Hansestadt Bremen", assemble(bremen, names = names).region("europe/germany/bremen")?.name)
    }

    @Test
    fun `a package that is also a parent keeps its package and is not duplicated`() {
        val germany = packaged("europe/germany", BoundingBox(5.8, 47.2, 15.1, 55.1), "Germany")

        val catalog = assemble(germany, bremen)

        assertEquals(listOf("europe", "europe/germany", "europe/germany/bremen"), catalog.regions.map { it.id.value })
        assertNotNull(catalog.region("europe/germany")?.regionPackage)
        assertEquals(BoundingBox(5.8, 47.2, 15.1, 55.1), catalog.region("europe/germany")?.bounds)
    }

    @Test
    fun `every parent is in the list and the output is sorted`() {
        val catalog = assemble(paris, hamburg, bremen)
        val ids = catalog.regions.map { it.id }.toSet()

        assertEquals(catalog.regions.map { it.id.value }.sorted(), catalog.regions.map { it.id.value })
        catalog.regions.forEach { region -> region.parentId?.let { parent -> assert(parent in ids) { "$parent missing" } } }
    }

    @Test
    fun `carries the schema version and time`() {
        val catalog = assemble(bremen)

        assertEquals(RegionCatalog.SCHEMA_VERSION, catalog.schemaVersion)
        assertEquals(now, catalog.generatedAt)
    }

    @Test
    fun `default names turn dashes into spaces and capitalize words`() {
        assertEquals("North America", RegionNames.defaultName(RegionId("north-america")))
        assertEquals("Bremen", RegionNames.defaultName(RegionId("europe/germany/bremen")))
    }
}
