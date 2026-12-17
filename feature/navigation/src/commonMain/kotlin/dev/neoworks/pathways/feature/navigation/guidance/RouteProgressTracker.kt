package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.feature.navigation.geo.GeoMath
import dev.neoworks.pathways.feature.navigation.geo.SegmentProjection

/**
 * Follows a moving position along one [Route]: snaps each position onto the route line and derives how
 * far is left, how long it takes and which maneuver comes next.
 *
 * It remembers where it was and looks forward from there first, so a road that runs past itself (a
 * loop, a parallel street) never makes the position jump to the wrong part of the route. Only when
 * the position is far from everything ahead does it search the whole route, which recovers from a
 * GPS jump or a shortcut taken. One tracker is for one route; make a new one for a new route.
 */
internal class RouteProgressTracker(route: Route) {
    private val geometry = RouteGeometry(route)
    private val instructions = route.instructions
    private var currentSegment = 0

    /** Snaps [position] to the route. Call with every location fix, in order. */
    fun update(position: GeoPoint): RouteProgress {
        if (geometry.segmentCount == 0) return progressOfSingleOrEmptyRoute(position)

        val nearest = nearestSegment(position)
        currentSegment = nearest.segment
        val along = geometry.metersTo(nearest.segment) + nearest.projection.fraction * segmentLength(nearest.segment)
        return progressAt(nearest, along)
    }

    private class Candidate(val segment: Int, val projection: SegmentProjection)

    private fun nearestSegment(position: GeoPoint): Candidate {
        val windowEnd = lastSegmentWithin(geometry.metersTo(currentSegment) + LOOKAHEAD_METERS)
        val ahead = nearestIn(position, currentSegment..windowEnd)
        if (ahead.projection.distanceMeters <= TRUSTED_OFFSET_METERS) return ahead

        val anywhere = nearestIn(position, 0 until geometry.segmentCount)
        return if (anywhere.projection.distanceMeters + SWITCH_MARGIN_METERS < ahead.projection.distanceMeters) anywhere else ahead
    }

    private fun nearestIn(position: GeoPoint, segments: IntRange): Candidate {
        var best: Candidate? = null
        for (segment in segments) {
            val projection = GeoMath.project(position, geometry.points[segment], geometry.points[segment + 1])
            if (best == null || projection.distanceMeters < best.projection.distanceMeters) best = Candidate(segment, projection)
        }
        return checkNotNull(best) { "empty segment range" }
    }

    /** The last segment that starts no further along the route than [meters]. */
    private fun lastSegmentWithin(meters: Double): Int {
        var segment = currentSegment
        while (segment + 1 < geometry.segmentCount && geometry.metersTo(segment + 1) <= meters) segment++
        return segment
    }

    private fun segmentLength(segment: Int): Double = geometry.metersTo(segment + 1) - geometry.metersTo(segment)

    private fun progressAt(nearest: Candidate, along: Double): RouteProgress {
        val remaining = (geometry.totalMeters - along).coerceAtLeast(0.0)
        val next = nextInstructionIndex(nearest.segment)
        return RouteProgress(
            snappedPoint = nearest.projection.point,
            offsetMeters = nearest.projection.distanceMeters,
            alongMeters = along,
            remainingMeters = remaining,
            remainingSeconds = remainingSeconds(along, remaining, next),
            segmentIndex = nearest.segment,
            routeBearingDegrees = geometry.bearingOfSegment(nearest.segment),
            nextInstructionIndex = next,
            distanceToNextInstructionMeters =
            next?.let { (geometry.metersTo(instructions[it].pointIndex) - along).coerceAtLeast(0.0) } ?: remaining,
        )
    }

    /** The first maneuver that starts beyond the current segment; the arrival once all others are behind. */
    private fun nextInstructionIndex(segment: Int): Int? {
        if (instructions.isEmpty()) return null
        val ahead = instructions.indexOfFirst { it.pointIndex > segment }
        return if (ahead >= 0) ahead else instructions.lastIndex
    }

    /**
     * Time left: the unfinished part of the current leg (by distance) plus every leg after it. Falls back
     * to scaling the total when the route has no instructions to take times from.
     */
    private fun remainingSeconds(along: Double, remaining: Double, nextInstruction: Int?): Double {
        if (nextInstruction == null) {
            return if (geometry.totalMeters == 0.0) 0.0 else geometry.route.durationSeconds * remaining / geometry.totalMeters
        }
        val current = (nextInstruction - 1).coerceAtLeast(0)
        val legEnd = geometry.metersTo(instructions[nextInstruction].pointIndex)
        val legStart = geometry.metersTo(instructions[current].pointIndex)
        val legLength = legEnd - legStart
        val unfinished = if (legLength <= 0.0 || current == nextInstruction) 0.0 else ((legEnd - along) / legLength).coerceIn(0.0, 1.0)
        val currentLegSeconds = if (current == nextInstruction) 0.0 else instructions[current].durationSeconds * unfinished
        val laterSeconds = (nextInstruction until instructions.size).sumOf { instructions[it].durationSeconds }
        return currentLegSeconds + laterSeconds
    }

    private fun progressOfSingleOrEmptyRoute(position: GeoPoint): RouteProgress {
        val point = geometry.points.firstOrNull() ?: position
        return RouteProgress(
            snappedPoint = point,
            offsetMeters = GeoMath.distanceMeters(position, point),
            alongMeters = 0.0,
            remainingMeters = 0.0,
            remainingSeconds = 0.0,
            segmentIndex = 0,
            routeBearingDegrees = 0.0,
            nextInstructionIndex = instructions.lastIndex.takeIf { it >= 0 },
            distanceToNextInstructionMeters = 0.0,
        )
    }

    private companion object {
        /** How far ahead of the last position the next one is expected; fast cars cover this in about a minute. */
        const val LOOKAHEAD_METERS = 1_500.0

        /** Closer than this to the route ahead, the position is believed to be there. */
        const val TRUSTED_OFFSET_METERS = 60.0

        /** A far-away part of the route must be this much closer to win over the expected one. */
        const val SWITCH_MARGIN_METERS = 25.0
    }
}
