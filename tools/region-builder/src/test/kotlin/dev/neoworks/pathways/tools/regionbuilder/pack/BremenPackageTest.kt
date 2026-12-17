package dev.neoworks.pathways.tools.regionbuilder.pack

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.core.routing.graphhopper.GraphHopperRouter
import dev.neoworks.pathways.tools.regionbuilder.map.PmtilesHeader
import dev.neoworks.pathways.tools.regionbuilder.sha256
import dev.neoworks.pathways.tools.regionbuilder.temporaryDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import java.io.File
import java.sql.DriverManager
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Checks the real package of Bremen that the walkthrough in tools/region-builder/README.md builds into
 * `work/site`. Skipped when that has not been built.
 */
class BremenPackageTest {
    private val site = File(System.getProperty("regionBuilder.workDir", "work"), "site")
    private val region: CatalogRegion? = site.resolve("catalog.json").takeIf { it.isFile }?.let { catalog ->
        BuilderJson.decodeFromString(RegionCatalog.serializer(), catalog.readText()).regions.firstOrNull {
            it.id.value ==
                "europe/germany/bremen"
        }
    }

    private fun built(): CatalogRegion {
        assumeTrue("Bremen has not been built; see tools/region-builder/README.md", region?.regionPackage != null)
        return checkNotNull(region)
    }

    private fun file(kind: PackageFileKind): File {
        val entry = checkNotNull(built().regionPackage).files.single { it.kind == kind }
        return File(site, entry.url)
    }

    @Test
    fun `files match the sizes and hashes in the catalog`() {
        checkNotNull(built().regionPackage).files.forEach { entry ->
            val file = File(site, entry.url)
            assertEquals(entry.sizeBytes, file.length(), entry.url)
            assertEquals(entry.sha256, file.sha256(), entry.url)
        }
    }

    @Test
    fun `tiles are PMTiles v3 for zoom 0 to 14 around Bremen`() {
        val header = PmtilesHeader.read(file(PackageFileKind.Map))

        assertEquals(3, header.version)
        assertEquals(0, header.minZoom)
        assertEquals(14, header.maxZoom)
        assertTrue(GeoPoint(53.0758, 8.8072) in header.bounds, "Bremen's Rathaus is inside ${header.bounds}")
        assertEquals(header.bounds, built().bounds)
    }

    @Test
    fun `search finds Bremen's streets, addresses and places`() {
        DriverManager.getConnection("jdbc:sqlite:${file(PackageFileKind.Search).absolutePath}").use { connection ->
            fun names(match: String): List<String> = connection.createStatement().use { statement ->
                statement.executeQuery(
                    "SELECT p.name FROM place_fts f JOIN place p ON p.id = f.rowid WHERE place_fts MATCH '$match' ORDER BY p.rank DESC, p.name LIMIT 20",
                ).use { rows -> generateSequence { if (rows.next()) rows.getString(1) else null }.toList() }
            }

            assertTrue("Obernstraße" in names("obernstr*"), "street by prefix")
            assertTrue("Bremen" in names("bremen"), "the city itself")
            assertTrue(names("hauptbahnhof").isNotEmpty(), "the main station")
            assertTrue(names("\"obernstraße 1\"*").any { it.startsWith("Obernstraße 1") }, "a house address")

            val meta = connection.createStatement().use { s ->
                s.executeQuery("SELECT value FROM meta WHERE key = 'region_id'").use {
                    it.next()
                    it.getString(1)
                }
            }
            assertEquals("europe/germany/bremen", meta)
        }
    }

    @Test
    fun `the routing graph loads and routes between two points in Bremen`() = runTest {
        val installed = temporaryDirectory("bremen-installed")
        ZipFile(file(PackageFileKind.Routing)).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                val target = File(installed, "routing/${entry.name}").also { it.parentFile.mkdirs() }
                zip.getInputStream(entry).use { input -> target.outputStream().use(input::copyTo) }
            }
        }
        val bremen = built()
        val region =
            InstalledRegion(
                bremen.id,
                bremen.name,
                bremen.bounds,
                checkNotNull(bremen.regionPackage).version,
                0,
                installed.absolutePath,
                setOf(PackageFileKind.Routing),
            )
        val router = GraphHopperRouter(flowOf(listOf(region)), Dispatchers.IO, Dispatchers.Default)

        val hauptbahnhof = GeoPoint(53.0836, 8.8137)
        val university = GeoPoint(53.1067, 8.8517)

        for (mode in TravelMode.entries) {
            val route = assertIs<RouteResult.Success>(router.route(RouteRequest(hauptbahnhof, university, mode = mode)), "$mode").route
            // About 4 km as the crow flies; any sensible road route is between 4 and 8 km.
            assertTrue(route.distanceMeters in 3_500.0..9_000.0, "$mode distance ${route.distanceMeters}")
            assertTrue(route.points.size > 10)
            assertEquals(Maneuver.Depart, route.instructions.first().maneuver)
            assertEquals(Maneuver.Arrive, route.instructions.last().maneuver)
            assertTrue(route.instructions.any { it.streetName != null }, "$mode has street names")
        }
        val car = assertIs<RouteResult.Success>(router.route(RouteRequest(hauptbahnhof, university, mode = TravelMode.Car))).route
        val foot = assertIs<RouteResult.Success>(router.route(RouteRequest(hauptbahnhof, university, mode = TravelMode.Foot))).route
        assertTrue(
            car.durationSeconds < foot.durationSeconds / 3,
            "driving (${car.durationSeconds}s) is much faster than walking (${foot.durationSeconds}s)",
        )
    }
}
