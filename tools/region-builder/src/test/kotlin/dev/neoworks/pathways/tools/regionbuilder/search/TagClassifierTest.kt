package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.PlaceCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TagClassifierTest {
    private fun poi(vararg tags: Pair<String, String>) = TagClassifier.pointOfInterest(mapOf(*tags))

    @Test
    fun `settlements map to place categories`() {
        assertEquals(PlaceCategory.City, TagClassifier.settlement(mapOf("place" to "city"))?.category)
        assertEquals(PlaceCategory.Town, TagClassifier.settlement(mapOf("place" to "town"))?.category)
        assertEquals(PlaceCategory.Village, TagClassifier.settlement(mapOf("place" to "village"))?.category)
        assertEquals(PlaceCategory.Village, TagClassifier.settlement(mapOf("place" to "hamlet"))?.category)
        assertEquals(PlaceCategory.Suburb, TagClassifier.settlement(mapOf("place" to "suburb"))?.category)
        assertEquals(PlaceCategory.Suburb, TagClassifier.settlement(mapOf("place" to "neighbourhood"))?.category)
        assertNull(TagClassifier.settlement(mapOf("place" to "isolated_dwelling")))
    }

    @Test
    fun `points of interest map to categories`() {
        assertEquals(PlaceCategory.Food, poi("amenity" to "cafe")?.category)
        assertEquals(PlaceCategory.Fuel, poi("amenity" to "fuel")?.category)
        assertEquals(PlaceCategory.Health, poi("amenity" to "pharmacy")?.category)
        assertEquals(PlaceCategory.Shop, poi("shop" to "bakery")?.category)
        assertEquals(PlaceCategory.Lodging, poi("tourism" to "hotel")?.category)
        assertEquals(PlaceCategory.Leisure, poi("leisure" to "park")?.category)
        assertEquals(PlaceCategory.Transport, poi("railway" to "station")?.category)
        assertEquals(PlaceCategory.Transport, poi("highway" to "bus_stop")?.category)
        assertEquals(PlaceCategory.Other, poi("amenity" to "school")?.category)
        assertEquals(PlaceCategory.Other, poi("office" to "lawyer")?.category)
    }

    @Test
    fun `things that are not places of interest are ignored`() {
        assertNull(poi("building" to "yes"))
        assertNull(poi("shop" to "vacant"))
        assertNull(poi("tourism" to "information"))
        assertNull(poi("natural" to "tree"))
    }

    @Test
    fun `streets are roads and paths people can navigate to`() {
        assertEquals(PlaceCategory.Street, TagClassifier.street(mapOf("highway" to "residential"))?.category)
        assertEquals(PlaceCategory.Street, TagClassifier.street(mapOf("highway" to "footway"))?.category)
        assertNull(TagClassifier.street(mapOf("highway" to "service")))
        assertNull(TagClassifier.street(mapOf("highway" to "bus_stop")))
        assertNull(TagClassifier.street(mapOf("waterway" to "river")))
    }

    @Test
    fun `ranks run from places down to addresses on a scale of 0 to 100`() {
        val city = checkNotNull(TagClassifier.settlement(mapOf("place" to "city"))).rank
        val town = checkNotNull(TagClassifier.settlement(mapOf("place" to "town"))).rank
        val village = checkNotNull(TagClassifier.settlement(mapOf("place" to "village"))).rank
        val suburb = checkNotNull(TagClassifier.settlement(mapOf("place" to "suburb"))).rank
        val street = checkNotNull(TagClassifier.street(mapOf("highway" to "residential"))).rank
        val station = checkNotNull(poi("railway" to "station")).rank
        val shop = checkNotNull(poi("shop" to "bakery")).rank
        val busStop = checkNotNull(poi("highway" to "bus_stop")).rank

        val ordered = listOf(city, town, village, suburb, street, station, shop, busStop, TagClassifier.ADDRESS_RANK)
        assertEquals(ordered.sortedDescending(), ordered)
        assertEquals(ordered.distinct(), ordered, "each kind ranks strictly below the previous")
        assertTrue(ordered.all { it in 0..100 })
    }

    @Test
    fun `main roads outrank side streets`() {
        val primary = checkNotNull(TagClassifier.street(mapOf("highway" to "primary"))).rank
        val residential = checkNotNull(TagClassifier.street(mapOf("highway" to "residential"))).rank
        assertTrue(primary > residential)
    }
}
