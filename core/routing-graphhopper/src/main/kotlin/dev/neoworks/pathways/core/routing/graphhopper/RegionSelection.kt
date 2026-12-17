package dev.neoworks.pathways.core.routing.graphhopper

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RouteRequest

/**
 * The installed regions with routing data whose bounds contain every point of [request], the most
 * specific (smallest) first: a city's graph answers faster than its country's and has the same roads.
 * Callers fall back to the next one when the first finds no way, e.g. because the route would have to
 * leave the city.
 */
internal fun candidateRegions(installed: List<InstalledRegion>, request: RouteRequest): List<InstalledRegion> {
    val points: List<GeoPoint> = listOf(request.from) + request.via + request.to
    return installed
        .filter { PackageFileKind.Routing in it.kinds }
        .filter { region -> points.all { it in region.bounds } }
        .sortedBy { region -> with(region.bounds) { (east - west) * (north - south) } }
}
