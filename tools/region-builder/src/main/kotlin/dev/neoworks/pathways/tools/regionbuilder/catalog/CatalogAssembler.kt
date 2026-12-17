package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.RegionCatalog
import dev.neoworks.pathways.core.model.RegionId
import kotlin.time.Instant

/** Combines built packages into a [RegionCatalog] with the grouping nodes (`europe`, `europe/germany`, ...) above them. */
internal object CatalogAssembler {
    /**
     * [packages] are regions with a package (the newest version of each). Every ancestor of a package that
     * is not itself a package becomes a grouping node whose extent is the union of everything below it,
     * unless [names] gives one. The result is sorted by id, so the output is stable between runs.
     */
    fun assemble(packages: List<CatalogRegion>, names: RegionNames, generatedAt: Instant): RegionCatalog {
        val byId = packages.associateBy { it.id }
        val groupingIds = packages.flatMap { ancestors(it.id) }.toSet() - byId.keys
        val groups = groupingIds.map { id -> CatalogRegion(id, names.nameOf(id), names.boundsOf(id) ?: unionBelow(id, packages)) }
        // A configured name wins over the name the package was built with.
        val renamed = packages.map { region -> if (names.hasName(region.id)) region.copy(name = names.nameOf(region.id)) else region }
        val regions = (renamed + groups).sortedBy { it.id.value }
        return RegionCatalog(RegionCatalog.SCHEMA_VERSION, generatedAt, regions)
    }

    private fun ancestors(id: RegionId): List<RegionId> = generateSequence(id.parent) { it.parent }.toList()

    private fun unionBelow(id: RegionId, packages: List<CatalogRegion>): BoundingBox {
        val prefix = id.value + "/"
        val below = packages.filter { it.id.value.startsWith(prefix) }.map { it.bounds }
        return BoundingBox(
            west = below.minOf { it.west },
            south = below.minOf { it.south },
            east = below.maxOf { it.east },
            north = below.maxOf { it.north },
        )
    }
}
