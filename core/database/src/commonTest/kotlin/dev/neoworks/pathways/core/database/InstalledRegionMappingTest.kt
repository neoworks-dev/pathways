package dev.neoworks.pathways.core.database

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class InstalledRegionMappingTest {
    private val region = InstalledRegion(
        id = RegionId("europe/germany/bremen"),
        name = "Bremen",
        bounds = BoundingBox(west = 8.48, south = 53.01, east = 8.99, north = 53.61),
        version = LocalDate(2026, 12, 1),
        sizeBytes = 74_000_000,
        directory = "/data/regions/europe/germany/bremen",
        kinds = setOf(PackageFileKind.Map, PackageFileKind.Routing),
    )

    @Test
    fun `entity round trip keeps every field`() {
        val entity = region.toEntity(installedAt = Instant.fromEpochMilliseconds(1_700_000_000_000))

        assertEquals(1_700_000_000_000, entity.installedAtEpochMillis)
        assertEquals(region, entity.toModel())
    }

    @Test
    fun `unknown kinds in the database are ignored`() {
        val entity = region.toEntity(Instant.fromEpochMilliseconds(0)).copy(kinds = "Map,Hologram")

        assertEquals(setOf(PackageFileKind.Map), entity.toModel().kinds)
    }
}
