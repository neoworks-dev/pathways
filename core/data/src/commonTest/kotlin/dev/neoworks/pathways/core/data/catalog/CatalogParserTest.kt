package dev.neoworks.pathways.core.data.catalog

import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.data.testing.CATALOG_URL
import dev.neoworks.pathways.core.model.PackageFileKind
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CatalogParserTest {
    private val parser = CatalogParser()

    @Test
    fun `parses regions and resolves relative file urls against the catalog url`() {
        val catalog = parser.parse(catalogJson(schemaVersion = 1), CATALOG_URL).getOrThrow()

        assertEquals(listOf("europe", "europe/germany/bremen"), catalog.regions.map { it.id.value })
        assertNull(catalog.regions[0].regionPackage)
        val files = catalog.regions[1].regionPackage?.files.orEmpty()
        assertEquals(LocalDate(2026, 12, 1), catalog.regions[1].regionPackage?.version)
        assertEquals(
            listOf(
                "https://maps.example.org/pathways/europe/germany/bremen/map.pmtiles",
                "https://cdn.example.org/bremen/search.sqlite",
                "https://maps.example.org/files/routing.zip",
            ),
            files.map { it.url },
        )
        assertEquals(PackageFileKind.Routing, files.last().kind)
    }

    @Test
    fun `refuses a schema newer than the app knows even if the rest would not decode`() {
        val result = parser.parse("""{"schemaVersion": 2, "regions": "something new"}""", CATALOG_URL)

        val failure = assertIs<CatalogException.UnsupportedSchema>(result.exceptionOrNull())
        assertEquals(2, failure.schemaVersion)
    }

    @Test
    fun `ignores unknown fields`() {
        val result = parser.parse(catalogJson(schemaVersion = 1, extra = """"futureField": {"a": 1},"""), CATALOG_URL)

        assertEquals(2, result.getOrThrow().regions.size)
    }

    @Test
    fun `reports text that is not a catalog as malformed`() {
        listOf(
            "not json",
            "{}",
            """{"schemaVersion": 1}""",
            catalogJson(schemaVersion = 1).replace("europe/germany/bremen", "Europe/Germany"),
        ).forEach { text ->
            assertIs<CatalogException.Malformed>(parser.parse(text, CATALOG_URL).exceptionOrNull(), text)
        }
    }

    @Test
    fun `resolves urls like a browser`() {
        assertEquals("https://a.org/x/y/f.bin", resolveUrl("https://a.org/x/catalog.json", "y/f.bin"))
        assertEquals("https://a.org/f.bin", resolveUrl("https://a.org/x/catalog.json", "/f.bin"))
        assertEquals("https://a.org/f.bin", resolveUrl("https://a.org/x/catalog.json", "../f.bin"))
        assertEquals("https://b.org/f.bin", resolveUrl("https://a.org/x/catalog.json", "https://b.org/f.bin"))
    }

    private fun catalogJson(schemaVersion: Int, extra: String = "") = """
        {
          "schemaVersion": $schemaVersion,
          $extra
          "generatedAt": "2026-12-01T04:00:00Z",
          "regions": [
            { "id": "europe", "name": "Europe", "bbox": [-25.0, 34.0, 45.0, 72.0] },
            {
              "id": "europe/germany/bremen", "name": "Bremen", "bbox": [8.48, 53.01, 8.99, 53.61],
              "package": {
                "version": "2026-12-01",
                "files": [
                  { "kind": "map", "url": "europe/germany/bremen/map.pmtiles", "sizeBytes": 10, "sha256": "aa" },
                  { "kind": "search", "url": "https://cdn.example.org/bremen/search.sqlite", "sizeBytes": 5, "sha256": "bb" },
                  { "kind": "routing", "url": "../files/routing.zip", "sizeBytes": 7, "sha256": "cc" }
                ]
              }
            }
          ]
        }
    """.trimIndent()
}
