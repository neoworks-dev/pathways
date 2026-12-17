package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.RegionId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogTreeTest {
    private val tree = CatalogTree(sampleCatalog.regions)

    private fun names(regions: List<CatalogRegion>) = regions.map { it.name }

    @Test
    fun `top level lists the regions without a parent sorted by name`() {
        assertEquals(listOf("Africa", "Europe"), names(tree.childrenOf(null)))
    }

    @Test
    fun `children are sorted by name regardless of catalog order`() {
        assertEquals(listOf("Andorra", "Germany"), names(tree.childrenOf(RegionId("europe"))))
        assertEquals(listOf("Bremen", "Hamburg"), names(tree.childrenOf(RegionId("europe/germany"))))
    }

    @Test
    fun `a region can have both children and a package`() {
        val germany = tree[RegionId("europe/germany")]

        assertEquals(2, tree.childCount(RegionId("europe/germany")))
        assertTrue(germany?.regionPackage != null)
    }

    @Test
    fun `ancestors run from the outermost`() {
        assertEquals(listOf("Europe", "Germany"), names(tree.ancestorsOf(RegionId("europe/germany/bremen"))))
        assertEquals(emptyList(), names(tree.ancestorsOf(RegionId("europe"))))
    }

    @Test
    fun `a region whose parent is missing is shown at the top`() {
        val orphan = CatalogTree(listOf(downloadable("asia/japan", "Japan"), group("europe", "Europe")))

        assertEquals(listOf("Europe", "Japan"), names(orphan.childrenOf(null)))
    }

    @Test
    fun `search finds regions at any depth ignoring case and puts prefix matches first`() {
        val tree =
            CatalogTree(
                sampleCatalog.regions + group("europe/germany/bremerhaven", "Bremerhaven") + downloadable("europe/lembremen", "Lembremen"),
            )

        assertEquals(listOf("Bremen", "Bremerhaven", "Lembremen"), names(tree.search("BREM")))
        assertEquals(listOf("Bremen"), names(tree.search(" bremen ")).take(1))
    }

    @Test
    fun `search matches grouping nodes too`() {
        assertEquals(listOf("Europe"), names(tree.search("europ")))
    }

    @Test
    fun `a blank search finds nothing`() {
        assertEquals(emptyList(), tree.search("   "))
    }
}
