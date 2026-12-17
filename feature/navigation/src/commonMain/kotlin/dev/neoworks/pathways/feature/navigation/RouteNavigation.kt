package dev.neoworks.pathways.feature.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import dev.neoworks.pathways.core.model.GeoPoint
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.dsl.module

/** Plan a route from the current location to a destination. */
@Serializable
data class RoutePlannerRoute(val destinationLatitude: Double, val destinationLongitude: Double, val destinationName: String? = null)

/** Turn-by-turn guidance along the route chosen in the planner. */
@Serializable
data object GuidanceRoute

fun NavGraphBuilder.navigationScreens(onBack: () -> Unit, onStartGuidance: () -> Unit, onExitGuidance: () -> Unit) {
    composable<RoutePlannerRoute> { entry ->
        val route = entry.toRoute<RoutePlannerRoute>()
        RoutePlannerScreen(
            destination = GeoPoint(route.destinationLatitude, route.destinationLongitude),
            destinationName = route.destinationName,
            onBack = onBack,
            onStartGuidance = onStartGuidance,
        )
    }
    composable<GuidanceRoute> {
        GuidanceScreen(onExit = onExitGuidance)
    }
}

val navigationFeatureModule: Module = module {
    // TODO(navigation): the active route holder and the ViewModels.
}
