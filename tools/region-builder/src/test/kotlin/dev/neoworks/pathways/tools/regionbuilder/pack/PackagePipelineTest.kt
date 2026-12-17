package dev.neoworks.pathways.tools.regionbuilder.pack

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.core.routing.graphhopper.GraphHopperRouter
import dev.neoworks.pathways.tools.regionbuilder.TinyRegion
import dev.neoworks.pathways.tools.regionbuilder.catalog.CatalogStep
import dev.neoworks.pathways.tools.regionbuilder.catalog.RegionNames
import dev.neoworks.pathways.tools.regionbuilder.fakePmtiles
import dev.neoworks.pathways.tools.regionbuilder.map.MapTilesOptions
import dev.neoworks.pathways.tools.regionbuilder.sha256
import dev.neoworks.pathways.tools.regionbuilder.temporaryDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.io.File
import java.sql.DriverManager
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Builds a whole (tiny) package: search index and routing graph from an OSM file, with a stand-in for
 * the map, which needs Planetiler and its downloads. Then reads everything back the way the app does.
 */
class PackagePipelineTest {
    private val root = temporaryDirectory()
    private val id = RegionId("europe/germany/tiny")
    private val version = LocalDate(2026, 12, 1)
    private val directory = PackageLayout.directory(root, id, version)

    private val built: CatalogRegion by lazy { buildPackage() }

    private fun buildPackage(): CatalogRegion {
        val osm = File(root, "tiny.osm").also(TinyRegion::write)
        directory.mkdirs()
        fakePmtiles(File(directory, "map.pmtiles"), west = 8.79, south = 53.06, east = 8.83, north = 53.09)
        val spec = BuildSpec(
            osmFile = osm,
            id = id,
            name = "Tiny",
            outputRoot = root,
            workDirectory = File(root, "work"),
            version = version,
            bounds = null,
            steps = setOf(BuildStep.Search, BuildStep.Routing),
            mapOptions = MapTilesOptions(File(root, "work")),
        )
        return PackageBuilder(spec).build()
    }

    @Test
    fun `describes the package with relative urls, sizes and hashes`() {
        val region = built
        val files = assertNotNull(region.regionPackage).files

        assertEquals(listOf(PackageFileKind.Map, PackageFileKind.Search, PackageFileKind.Routing), files.map { it.kind })
        assertEquals(version, region.regionPackage?.version)
        files.forEach { file ->
            assertTrue(file.url.startsWith("europe/germany/tiny/2026-12-01/"), file.url)
            val onDisk = File(root, file.url)
            assertEquals(onDisk.length(), file.sizeBytes, file.url)
            assertEquals(onDisk.sha256(), file.sha256, file.url)
            assertTrue(file.sha256.matches(Regex("[0-9a-f]{64}")))
        }
    }

    @Test
    fun `the extent comes from the map's header`() {
        // The header stores degrees as integers of 1e-7, so compare with that tolerance.
        val bounds = built.bounds
        assertEquals(8.79, bounds.west, 1e-6)
        assertEquals(53.06, bounds.south, 1e-6)
        assertEquals(8.83, bounds.east, 1e-6)
        assertEquals(53.09, bounds.north, 1e-6)
    }

    @Test
    fun `search index has the documented schema and finds places by prefix and without accents`() {
        built
        DriverManager.getConnection("jdbc:sqlite:${File(directory, "search.sqlite").absolutePath}").use { connection ->
            val meta = connection.query("SELECT key, value FROM meta").associate { it[0].orEmpty() to it[1].orEmpty() }
            assertEquals(mapOf("schema_version" to "1", "region_id" to "europe/germany/tiny", "osm_date" to "2026-12-01"), meta)

            val tables = connection.query("SELECT name FROM sqlite_master WHERE type IN ('table', 'index') ORDER BY name").map { it[0] }
            assertTrue(listOf("meta", "place", "place_fts", "place_lat_lon").all { it in tables }, "tables were $tables")

            val cafe = connection.query(
                "SELECT p.name, p.category, p.address FROM place_fts f JOIN place p ON p.id = f.rowid WHERE place_fts MATCH 'cafe*'",
            )
            assertEquals(listOf(listOf(TinyRegion.CAFE, "Food", TinyRegion.CITY)), cafe)

            val house = connection.query("SELECT name, category, address, rank FROM place WHERE category = 'Address'")
            assertEquals(listOf(listOf(TinyRegion.HOUSE_ADDRESS, "Address", "${TinyRegion.HOUSE_ADDRESS}, ${TinyRegion.CITY}", "4")), house)

            val street = connection.query("SELECT address FROM place WHERE name = '${TinyRegion.STREET}'")
            assertEquals(listOf(listOf(TinyRegion.CITY)), street, "street segments merge into one result carrying the locality")

            val city = connection.query("SELECT category, address, rank FROM place WHERE name = '${TinyRegion.CITY}'").single()
            assertEquals(listOf("City", null, "95"), city)
        }
    }

    @Test
    fun `search index answers reverse lookups from a small box`() {
        built
        DriverManager.getConnection("jdbc:sqlite:${File(directory, "search.sqlite").absolutePath}").use { connection ->
            val around = connection.query(
                "SELECT name FROM place WHERE lat BETWEEN ${TinyRegion.latitude(2) - 0.0005} AND ${TinyRegion.latitude(2) + 0.0005} " +
                    "AND lon BETWEEN ${TinyRegion.longitude(3) - 0.0005} AND ${TinyRegion.longitude(3) + 0.001}",
            )
            assertTrue(listOf(TinyRegion.CAFE) in around, "found $around")
        }
    }

    @Test
    fun `routing zip holds a graph the app's router can use`() = runTest {
        built
        val installed = File(root, "installed").also { it.mkdirs() }
        ZipFile(File(directory, "routing.zip")).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                zip.getInputStream(entry).use { input ->
                    File(installed, "routing/${entry.name}").also { it.parentFile.mkdirs() }.outputStream().use(input::copyTo)
                }
            }
        }
        val region = InstalledRegion(id, "Tiny", built.bounds, version, 0, installed.absolutePath, setOf(PackageFileKind.Routing))
        val router = GraphHopperRouter(flowOf(listOf(region)), Dispatchers.IO, Dispatchers.Default)

        val from = GeoPoint(TinyRegion.latitude(0), TinyRegion.longitude(0))
        val to = GeoPoint(TinyRegion.latitude(5), TinyRegion.longitude(5))
        val car = assertIs<RouteResult.Success>(router.route(RouteRequest(from, to, mode = TravelMode.Car))).route
        val foot = assertIs<RouteResult.Success>(router.route(RouteRequest(from, to, mode = TravelMode.Foot))).route

        assertTrue(car.distanceMeters in 2000.0..2300.0, "car ${car.distanceMeters}")
        assertTrue(foot.distanceMeters < car.distanceMeters, "foot takes the footpath")
    }

    @Test
    fun `the catalog lists the package under grouping nodes`() {
        built
        CatalogStep.write(root, RegionNames())

        val catalog = BuilderJson.decodeFromString(RegionCatalog.serializer(), File(root, "catalog.json").readText())

        assertEquals(listOf("europe", "europe/germany", "europe/germany/tiny"), catalog.regions.map { it.id.value })
        assertEquals(built, catalog.regions.last())
        assertEquals("Germany", catalog.regions[1].name)
    }

    @Test
    fun `the catalog keeps the newest version of a region`() {
        built
        val newer = LocalDate(2026, 12, 15)
        val newerDirectory = PackageLayout.directory(root, id, newer).also { it.mkdirs() }
        directory.listFiles()?.forEach { it.copyTo(File(newerDirectory, it.name)) }
        val descriptor = File(newerDirectory, PackageLayout.DESCRIPTOR_NAME)
        descriptor.writeText(descriptor.readText().replace("2026-12-01", "2026-12-15"))

        val catalog = CatalogStep.write(root, RegionNames())

        assertEquals(newer, catalog.regions.last().regionPackage?.version)
    }

    private fun java.sql.Connection.query(sql: String): List<List<String?>> = createStatement().use { statement ->
        statement.executeQuery(sql).use { rows ->
            val columns = rows.metaData.columnCount
            generateSequence { if (rows.next()) (1..columns).map { rows.getString(it) } else null }.toList()
        }
    }
}
