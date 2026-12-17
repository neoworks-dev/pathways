package dev.neoworks.pathways.core.search

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.core.model.PlaceCategory
import dev.neoworks.pathways.core.model.RegionId
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceRankerTest {
    private val bremen = GeoPoint(53.08, 8.80)
    private val hamburg = GeoPoint(53.55, 9.99)

    private fun hit(osmId: String, location: GeoPoint = bremen, bm25: Double = -8.0, importance: Int = 20) = IndexHit(
        place = Place(osmId, osmId, PlaceCategory.Other, location, address = null, regionId = RegionId("europe")),
        bm25 = bm25,
        importance = importance,
    )

    private fun order(hits: List<IndexHit>, near: GeoPoint? = null, limit: Int = 10) = PlaceRanker.rank(hits, near, limit).map { it.osmId }

    @Test
    fun aBetterTextMatchWins() {
        assertEquals(listOf("strong", "weak"), order(listOf(hit("weak", bm25 = -3.0), hit("strong", bm25 = -9.0))))
    }

    @Test
    fun amongEqualMatchesTheMoreImportantPlaceWins() {
        assertEquals(listOf("city", "shop"), order(listOf(hit("shop", importance = 5), hit("city", importance = 80))))
    }

    @Test
    fun amongEqualMatchesTheCloserPlaceWins() {
        val hits = listOf(hit("far", location = hamburg), hit("near", location = bremen))

        assertEquals(listOf("near", "far"), order(hits, near = bremen))
    }

    @Test
    fun distanceIsIgnoredWithoutAPosition() {
        val hits = listOf(hit("a", location = hamburg, importance = 10), hit("b", location = bremen, importance = 50))

        assertEquals(listOf("b", "a"), order(hits, near = null))
    }

    @Test
    fun aMuchBetterMatchBeatsProximity() {
        val hits = listOf(hit("close but weak", location = bremen, bm25 = -2.0), hit("far but exact", location = hamburg, bm25 = -14.0))

        assertEquals(listOf("far but exact", "close but weak"), order(hits, near = bremen))
    }

    @Test
    fun aPlaceInTwoRegionsAppearsOnce() {
        val hits = listOf(hit("n1", bm25 = -5.0), hit("n1", bm25 = -9.0), hit("n2", bm25 = -7.0))

        assertEquals(listOf("n1", "n2"), order(hits))
    }

    @Test
    fun theResultIsCutAtTheLimit() {
        val hits = (1..5).map { hit("n$it", bm25 = -it.toDouble()) }

        assertEquals(listOf("n5", "n4"), order(hits, limit = 2))
    }
}
