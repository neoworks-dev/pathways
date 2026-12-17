package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.config.Profile
import com.graphhopper.routing.WeightingFactory
import com.graphhopper.routing.ev.TurnRestriction
import com.graphhopper.routing.util.EncodingManager
import com.graphhopper.routing.weighting.DefaultTurnCostProvider
import com.graphhopper.routing.weighting.TurnCostProvider
import com.graphhopper.routing.weighting.Weighting
import com.graphhopper.routing.weighting.custom.CustomWeighting
import com.graphhopper.storage.BaseGraph
import com.graphhopper.util.PMap
import com.graphhopper.util.Parameters

/**
 * Creates GraphHopper's own [CustomWeighting] but feeds it speeds and priorities from our
 * [VehicleModel]s instead of a Janino-compiled custom model, which does not run on Android.
 * The structure follows GraphHopper's `DefaultWeightingFactory`.
 */
internal class PathwaysWeightingFactory(private val graph: BaseGraph, private val encodingManager: EncodingManager) : WeightingFactory {
    override fun createWeighting(profile: Profile, requestHints: PMap, disableTurnCosts: Boolean): Weighting {
        val model = vehicleModelFor(profile.name, encodingManager)
        val parameters = CustomWeighting.Parameters(
            { edge, reverse -> model.speedKmh(edge, reverse) },
            { model.maxSpeedKmh },
            { edge, reverse -> model.priority(edge, reverse) },
            { VehicleModel.MAX_PRIORITY },
            { _, _, _, _, _ -> NO_TURN_PENALTY },
            model.distanceInfluenceSecondsPerKilometer,
            Parameters.Routing.DEFAULT_HEADING_PENALTY,
        )
        return CustomWeighting(turnCostProvider(profile, disableTurnCosts, parameters), parameters)
    }

    private fun turnCostProvider(profile: Profile, disableTurnCosts: Boolean, parameters: CustomWeighting.Parameters): TurnCostProvider {
        if (!profile.hasTurnCosts() || disableTurnCosts) return TurnCostProvider.NO_TURN_COST_PROVIDER
        val restrictions = encodingManager.getTurnBooleanEncodedValue(TurnRestriction.key(profile.name))
        return DefaultTurnCostProvider(restrictions, graph, profile.turnCostsConfig, parameters.turnPenaltyMapping)
    }

    private companion object {
        const val NO_TURN_PENALTY = 0.0
    }
}
