package dev.neoworks.pathways.core.routing.graphhopper

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.TravelMode
import kotlin.test.Test
import kotlin.test.assertEquals

class RegionSelectionTest {
    private val city = GridGraph.region(id = "de/city", bounds = BoundingBox(8.0, 53.0, 9.0, 54.0))
    private val country = GridGraph.region(id = "de", bounds = BoundingBox(6.0, 47.0, 15.0, 55.0))
    private val elsewhere = GridGraph.region(id = "fr", bounds = BoundingBox(-5.0, 42.0, 8.0, 51.0))

    private fun request(from: GeoPoint, to: GeoPoint, via: List<GeoPoint> = emptyList()) = RouteRequest(from, to, via, TravelMode.Car)

    @Test
    fun `the smallest region containing both ends comes first`() {
        val result = candidateRegions(listOf(country, city, elsewhere), request(GeoPoint(53.5, 8.5), GeoPoint(53.2, 8.9)))

        assertEquals(listOf("de/city", "de"), result.map { it.id.value })
    }

    @Test
    fun `a route leaving the city needs the larger region`() {
        val result = candidateRegions(listOf(country, city), request(GeoPoint(53.5, 8.5), GeoPoint(50.0, 9.0)))

        assertEquals(listOf("de"), result.map { it.id.value })
    }

    @Test
    fun `via points must be covered too`() {
        val result =
            candidateRegions(listOf(city, country), request(GeoPoint(53.5, 8.5), GeoPoint(53.2, 8.9), via = listOf(GeoPoint(50.0, 9.0))))

        assertEquals(listOf("de"), result.map { it.id.value })
    }

    @Test
    fun `regions without routing data are ignored`() {
        val mapOnly = GridGraph.region(id = "de/maponly", bounds = city.bounds, kinds = setOf(PackageFileKind.Map))

        assertEquals(emptyList(), candidateRegions(listOf(mapOnly), request(GeoPoint(53.5, 8.5), GeoPoint(53.2, 8.9))))
    }
}
