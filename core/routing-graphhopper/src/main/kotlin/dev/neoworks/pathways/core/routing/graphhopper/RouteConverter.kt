package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.GHResponse
import com.graphhopper.ResponsePath
import com.graphhopper.util.Instruction
import com.graphhopper.util.PointList
import com.graphhopper.util.RoundaboutInstruction
import com.graphhopper.util.exceptions.ConnectionNotFoundException
import com.graphhopper.util.exceptions.MaximumNodesExceededException
import com.graphhopper.util.exceptions.PointDistanceExceededException
import com.graphhopper.util.exceptions.PointNotFoundException
import com.graphhopper.util.exceptions.PointOutOfBoundsException
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.RouteInstruction
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode

private const val MILLIS_PER_SECOND = 1000.0

/** Turns a GraphHopper answer into the app's [RouteResult]; errors become failure variants, never exceptions. */
internal fun GHResponse.toRouteResult(mode: TravelMode): RouteResult {
    if (hasErrors()) return errors.first().toFailure()
    return RouteResult.Success(best.toRoute(mode))
}

private fun Throwable.toFailure(): RouteResult.Failure = when (this) {
    is PointNotFoundException, is PointOutOfBoundsException -> RouteResult.PointNotRoutable
    is ConnectionNotFoundException, is MaximumNodesExceededException, is PointDistanceExceededException -> RouteResult.NoPathFound
    else -> RouteResult.Error(message ?: javaClass.simpleName)
}

private fun ResponsePath.toRoute(mode: TravelMode): Route = Route(
    points = points.toGeoPoints(),
    distanceMeters = distance,
    durationSeconds = time / MILLIS_PER_SECOND,
    instructions = instructionList(),
    mode = mode,
)

private fun ResponsePath.instructionList(): List<RouteInstruction> {
    var pointIndex = 0
    return instructions.mapIndexed { index, instruction ->
        val result = instruction.toRouteInstruction(isFirst = index == 0, pointIndex = pointIndex)
        // An instruction owns its own points but not the first point of the next one.
        pointIndex += instruction.points.size()
        result
    }
}

private fun Instruction.toRouteInstruction(isFirst: Boolean, pointIndex: Int): RouteInstruction = RouteInstruction(
    maneuver = if (isFirst && sign != Instruction.FINISH) Maneuver.Depart else sign.toManeuver(),
    streetName = name.takeIf { it.isNotBlank() },
    distanceMeters = distance,
    durationSeconds = time / MILLIS_PER_SECOND,
    pointIndex = pointIndex,
    roundaboutExit = (this as? RoundaboutInstruction)?.exitNumber?.takeIf { it > 0 },
)

private fun Int.toManeuver(): Maneuver = when (this) {
    Instruction.TURN_SLIGHT_LEFT -> Maneuver.SlightLeft
    Instruction.TURN_LEFT -> Maneuver.Left
    Instruction.TURN_SHARP_LEFT -> Maneuver.SharpLeft
    Instruction.TURN_SLIGHT_RIGHT -> Maneuver.SlightRight
    Instruction.TURN_RIGHT -> Maneuver.Right
    Instruction.TURN_SHARP_RIGHT -> Maneuver.SharpRight
    Instruction.U_TURN_LEFT, Instruction.U_TURN_RIGHT, Instruction.U_TURN_UNKNOWN -> Maneuver.UTurn
    Instruction.KEEP_LEFT -> Maneuver.KeepLeft
    Instruction.KEEP_RIGHT -> Maneuver.KeepRight
    Instruction.USE_ROUNDABOUT -> Maneuver.Roundabout
    Instruction.FINISH -> Maneuver.Arrive
    else -> Maneuver.Continue
}

private fun PointList.toGeoPoints(): List<GeoPoint> = List(size()) { index -> GeoPoint(getLat(index), getLon(index)) }
