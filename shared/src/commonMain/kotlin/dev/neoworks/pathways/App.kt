package dev.neoworks.pathways

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dev.neoworks.pathways.feature.map.MapRoute
import dev.neoworks.pathways.feature.map.mapScreen
import dev.neoworks.pathways.feature.navigation.GuidanceRoute
import dev.neoworks.pathways.feature.navigation.RoutePlannerRoute
import dev.neoworks.pathways.feature.navigation.navigationScreens
import dev.neoworks.pathways.feature.regions.RegionsRoute
import dev.neoworks.pathways.feature.regions.regionsScreen
import dev.neoworks.pathways.feature.search.SearchRoute
import dev.neoworks.pathways.feature.search.searchScreen
import dev.neoworks.ui.NeoTheme

/**
 * The root of the UI on every platform. Features don't know about each other:
 * this navigation graph is the only place that connects them.
 */
@Composable
fun App() {
    NeoTheme {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = MapRoute()) {
            mapScreen(
                onOpenRegions = { navController.navigate(RegionsRoute) },
                onOpenSearch = { navController.navigate(SearchRoute) },
                onPlanRoute = { destination, name ->
                    navController.navigate(RoutePlannerRoute(destination.latitude, destination.longitude, name))
                },
            )
            regionsScreen(onBack = navController::popBackStack)
            searchScreen(
                onBack = navController::popBackStack,
                onPlaceSelected = { place ->
                    navController.navigate(MapRoute(place.location.latitude, place.location.longitude, place.name)) {
                        popUpTo<MapRoute> { inclusive = true }
                    }
                },
            )
            navigationScreens(
                onBack = navController::popBackStack,
                onStartGuidance = { navController.navigate(GuidanceRoute) },
                onExitGuidance = { navController.popBackStack<MapRoute>(inclusive = false) },
                onOpenRegions = { navController.navigate(RegionsRoute) },
            )
        }
    }
}
