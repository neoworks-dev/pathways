package dev.neoworks.pathways.feature.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.feature.navigation.guidance.GuidanceScreen
import dev.neoworks.pathways.feature.navigation.guidance.GuidanceViewModel
import dev.neoworks.pathways.feature.navigation.planner.RoutePlannerScreen
import dev.neoworks.pathways.feature.navigation.planner.RoutePlannerViewModel
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Plan a route from the current location to a destination. */
@Serializable
data class RoutePlannerRoute(val destinationLatitude: Double, val destinationLongitude: Double, val destinationName: String? = null)

/** Turn-by-turn guidance along the route chosen in the planner. */
@Serializable
data object GuidanceRoute

/**
 * The route planner and guidance destinations.
 *
 * @param onStartGuidance Called when the user starts the planned route; navigate to [GuidanceRoute].
 * @param onExitGuidance Called when guidance ends (the user ended it, or arrived and is done).
 * @param onOpenRegions Opens the region browser. The planner offers it when no downloaded region
 *   covers a route; without it the hint to download maps is shown but has no button.
 */
fun NavGraphBuilder.navigationScreens(
    onBack: () -> Unit,
    onStartGuidance: () -> Unit,
    onExitGuidance: () -> Unit,
    onOpenRegions: (() -> Unit)? = null,
) {
    composable<RoutePlannerRoute> { entry ->
        val route = entry.toRoute<RoutePlannerRoute>()
        RoutePlannerScreen(
            destination = GeoPoint(route.destinationLatitude, route.destinationLongitude),
            destinationName = route.destinationName,
            onBack = onBack,
            onStartGuidance = onStartGuidance,
            onOpenRegions = onOpenRegions,
        )
    }
    composable<GuidanceRoute> {
        GuidanceScreen(onExit = onExitGuidance)
    }
}

val navigationFeatureModule: Module = module {
    // The chosen route outlives both screens' ViewModels: the planner writes it, guidance reads and replaces it.
    single { ActiveRouteHolder() }
    viewModel { parameters ->
        RoutePlannerViewModel(
            destination = parameters.get<GeoPoint>(),
            // Absent for a destination without a name.
            destinationName = parameters.getOrNull<String>(),
            locationProvider = get(),
            routingEngine = get(),
            activeRoute = get(),
        )
    }
    viewModel { GuidanceViewModel(activeRoute = get(), locationProvider = get(), routingEngine = get()) }
}
