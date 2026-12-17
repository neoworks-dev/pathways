package dev.neoworks.pathways.core.search

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.PlaceCategory
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlitePlaceSearchTest {
    private val fixture = SearchIndexFixture()
    private val regions = FakeInstalledRegions()
    private val search = SqlitePlaceSearch(SearchIndexes(regions), UnconfinedDispatchers)

    private val bremenCenter = GeoPoint(53.0758, 8.8072)
    private val bremenRows = listOf(
        PlaceRow("n1", "Bremen", "City", 53.0758, 8.8072, rank = 90),
        PlaceRow("n2", "Bremerhaven", "City", 53.5396, 8.5809, rank = 70),
        PlaceRow("n3", "Café Brehm", "Food", 53.0790, 8.8100, address = "Obernstraße 12, Bremen", rank = 10),
        PlaceRow("n4", "Obernstraße", "Street", 53.0770, 8.8060, address = "Bremen", rank = 20),
        PlaceRow("n5", "Köln Kiosk", "Shop", 53.0700, 8.8000, rank = 5),
    )

    @AfterTest
    fun tearDown() = fixture.delete()

    private fun install(vararg rows: Pair<String, List<PlaceRow>>) {
        regions.state.value = rows.map { (id, places) -> fixture.region(id, places) }
    }

    @Test
    fun withoutRegionsNothingIsFound() = runTest {
        assertEquals(emptyList(), search.search("bremen", near = null))
        assertNull(search.reverse(bremenCenter))
    }

    @Test
    fun blankQueryFindsNothing() = runTest {
        install("europe/germany/bremen" to bremenRows)

        assertEquals(emptyList(), search.search("  ", near = null))
    }

    @Test
    fun findsByNamePrefixOnTheLastWord() = runTest {
        install("europe/germany/bremen" to bremenRows)

        val names = search.search("brem", near = null).map { it.name }

        assertEquals(setOf("Bremen", "Bremerhaven"), names.take(2).toSet())
        // "Brehm" is no prefix match; the café only shows up through its address in Bremen, further down.
        assertTrue("Köln Kiosk" !in names)
    }

    @Test
    fun theBestNameMatchComesFirst() = runTest {
        install("europe/germany/bremen" to bremenRows)

        val first = search.search("bremen", near = null).first()

        assertEquals("Bremen", first.name)
        assertEquals(PlaceCategory.City, first.category)
    }

    @Test
    fun ignoresDiacriticsInBothDirections() = runTest {
        install("europe/germany/bremen" to bremenRows)

        assertEquals("Köln Kiosk", search.search("koln", near = null).single().name)
        assertEquals("Café Brehm", search.search("CAFE", near = null).single().name)
    }

    @Test
    fun findsPlacesByAddress() = runTest {
        install("europe/germany/bremen" to bremenRows)

        val places = search.search("obernstraße 12", near = null)

        assertEquals("Café Brehm", places.first().name)
        assertEquals("Obernstraße 12, Bremen", places.first().address)
    }

    @Test
    fun operatorsInTheQueryDoNotBreakTheSearch() = runTest {
        install("europe/germany/bremen" to bremenRows)

        // Typed as text: no syntax error, and a lone operator word is just a word that matches nothing.
        assertEquals("Bremen", search.search("bremen (", near = null).first().name)
        assertEquals(emptyList(), search.search("bremen AND", near = null))
        assertEquals(emptyList(), search.search("\"", near = null))
    }

    @Test
    fun theCloserOfTwoIdenticalNamesComesFirst() = runTest {
        val twins = listOf(
            PlaceRow("n10", "Rathaus", "Other", 53.55, 9.99, rank = 10),
            PlaceRow("n11", "Rathaus", "Other", 53.0758, 8.8072, rank = 10),
        )
        install("europe/germany" to twins)

        assertEquals("n11", search.search("rathaus", near = bremenCenter).first().osmId)
        assertEquals("n10", search.search("rathaus", near = GeoPoint(53.55, 9.99)).first().osmId)
    }

    @Test
    fun mergesRegionsAndDropsDuplicatesOfOverlappingOnes() = runTest {
        install(
            "europe/germany" to
                listOf(PlaceRow("n1", "Bremen", "City", 53.0758, 8.8072), PlaceRow("n20", "Bremgarten", "Village", 53.0, 8.0)),
            "europe/germany/bremen" to listOf(PlaceRow("n1", "Bremen", "City", 53.0758, 8.8072)),
        )

        val ids = search.search("brem", near = null).map { it.osmId }

        assertEquals(listOf("n1", "n20"), ids.sorted())
    }

    @Test
    fun placesCarryTheirRegion() = runTest {
        install("europe/germany/bremen" to bremenRows)

        assertEquals("europe/germany/bremen", search.search("bremen", near = null).first().regionId.value)
    }

    @Test
    fun limitsTheResult() = runTest {
        install("europe/germany/bremen" to bremenRows)

        assertEquals(1, search.search("brem", near = null, limit = 1).size)
    }

    @Test
    fun unknownCategoriesBecomeOther() = runTest {
        install("r" to listOf(PlaceRow("n1", "Thing", "Spaceport", 1.0, 1.0)))

        assertEquals(PlaceCategory.Other, search.search("thing", near = null).single().category)
    }

    @Test
    fun regionsRemovedAfterwardsAreNoLongerSearched() = runTest {
        install("europe/germany/bremen" to bremenRows)
        assertTrue(search.search("bremen", near = null).isNotEmpty())

        regions.state.value = emptyList()

        assertEquals(emptyList(), search.search("bremen", near = null))
    }

    @Test
    fun regionsWithoutASearchIndexAreSkipped() = runTest {
        regions.state.value = listOf(
            fixture.region("a", bremenRows, kinds = setOf(PackageFileKind.Map)),
            fixture.region("b", listOf(PlaceRow("n9", "Bremer Platz", "Street", 53.0, 8.0))),
        )

        assertEquals(listOf("n9"), search.search("bremer", near = null).map { it.osmId })
    }

    @Test
    fun aMissingOrDamagedFileDoesNotStopTheOtherRegions() = runTest {
        val broken = fixture.region("broken", emptyList()).copy(directory = "/nonexistent/place")
        regions.state.value = listOf(broken, fixture.region("ok", bremenRows))

        assertEquals("Bremen", search.search("bremen", near = null).first().name)
    }

    @Test
    fun reverseReturnsTheNearestPlaceWithinReach() = runTest {
        install("europe/germany/bremen" to bremenRows)

        val place = search.reverse(GeoPoint(53.07705, 8.80605))

        assertEquals("Obernstraße", place?.name)
    }

    @Test
    fun reverseWidensItsSearchButGivesUpFarFromEverything() = runTest {
        install("europe/germany/bremen" to bremenRows)

        // About 200 m from the nearest place: found at the third radius.
        assertEquals("Köln Kiosk", search.reverse(GeoPoint(53.0700, 8.8030))?.name)
        assertNull(search.reverse(GeoPoint(52.0, 8.0)))
    }

    @Test
    fun reversePicksTheNearestAcrossRegions() = runTest {
        install(
            "a" to listOf(PlaceRow("n1", "Far", "Other", 53.0001, 8.0002)),
            "b" to listOf(PlaceRow("n2", "Near", "Other", 53.00001, 8.00001)),
        )

        assertEquals("Near", search.reverse(GeoPoint(53.0, 8.0))?.name)
    }
}
