package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.RegionId

/**
 * The catalog's flat list as a tree (the parent of `europe/germany` is `europe`),
 * with the lookups the browser needs. A region whose parent is missing from the
 * catalog is treated as a top-level one rather than being lost.
 */
internal class CatalogTree(regions: List<CatalogRegion>) {
    private val byId: Map<RegionId, CatalogRegion> = regions.associateBy { it.id }
    private val childrenByParent: Map<RegionId?, List<CatalogRegion>> = regions
        .groupBy { region -> region.parentId?.takeIf { it in byId } }
        .mapValues { (_, siblings) -> siblings.sortedBy { it.name.lowercase() } }

    operator fun get(id: RegionId): CatalogRegion? = byId[id]

    /** The regions directly inside [folder]; the top level for null. */
    fun childrenOf(folder: RegionId?): List<CatalogRegion> = childrenByParent[folder].orEmpty()

    fun childCount(id: RegionId): Int = childrenOf(id).size

    /** The regions containing [id], outermost first, not including [id] itself. */
    fun ancestorsOf(id: RegionId): List<CatalogRegion> {
        val ancestors = ArrayDeque<CatalogRegion>()
        var parent = byId[id]?.parentId
        while (parent != null) {
            val region = byId[parent] ?: break
            ancestors.addFirst(region)
            parent = region.parentId
        }
        return ancestors
    }

    /** Regions at any depth whose name contains [query], best matches (names starting with it) first. */
    fun search(query: String): List<CatalogRegion> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        return byId.values
            .filter { needle in it.name.lowercase() }
            .sortedWith(
                compareBy<CatalogRegion> {
                    !it.name.lowercase().startsWith(needle)
                }.thenBy { it.name.lowercase() }.thenBy { it.id.value },
            )
    }
}
