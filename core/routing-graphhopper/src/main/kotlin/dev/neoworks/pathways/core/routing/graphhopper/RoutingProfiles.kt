package dev.neoworks.pathways.core.routing.graphhopper

import com.graphhopper.config.Profile
import com.graphhopper.util.TurnCostsConfig
import dev.neoworks.pathways.core.model.TravelMode

/** The GraphHopper profiles stored in every region's routing graph, one per [TravelMode]. */
internal object RoutingProfiles {
    const val CAR = "car"
    const val BIKE = "bike"
    const val FOOT = "foot"

    /** What the graph stores per road segment; everything the [VehicleModel]s and instructions read. */
    const val ENCODED_VALUES =
        "car_access, car_average_speed, road_access, " +
            "bike_access, bike_priority, bike_average_speed, bike_road_access, " +
            "foot_access, foot_priority, foot_average_speed, foot_road_access, " +
            "mtb_rating, hike_rating, roundabout, road_class, road_environment, max_speed"

    fun nameOf(mode: TravelMode): String = when (mode) {
        TravelMode.Car -> CAR
        TravelMode.Bike -> BIKE
        TravelMode.Foot -> FOOT
    }

    /**
     * The profiles, in the order they are stored. Their weighting is "custom" with an empty model: the
     * model is never compiled, [PathwaysWeightingFactory] answers instead (see [VehicleModel]).
     * Cars and bikes honour turn restrictions; pedestrians turn anywhere.
     */
    fun all(): List<Profile> = listOf(
        Profile(CAR).setTurnCostsConfig(TurnCostsConfig.car()),
        Profile(BIKE).setTurnCostsConfig(TurnCostsConfig.bike()),
        Profile(FOOT),
    )
}
