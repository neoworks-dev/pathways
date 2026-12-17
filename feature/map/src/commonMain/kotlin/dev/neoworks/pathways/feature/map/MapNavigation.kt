package dev.neoworks.pathways.feature.map

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import dev.neoworks.pathways.core.model.GeoPoint
import kotlinx.serialization.Serializable
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * The home screen: the map. When [focusLatitude]/[focusLongitude] are set (after
 * picking a search result), the map centers there and shows a pin labeled [focusName].
 */
@Serializable
data class MapRoute(val focusLatitude: Double? = null, val focusLongitude: Double? = null, val focusName: String? = null)

fun NavGraphBuilder.mapScreen(
    onOpenRegions: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlanRoute: (destination: GeoPoint, name: String?) -> Unit,
) {
    composable<MapRoute> { entry ->
        val route = entry.toRoute<MapRoute>()
        MapScreen(
            focus = route.focusLatitude?.let { lat -> route.focusLongitude?.let { lon -> GeoPoint(lat, lon) } },
            focusName = route.focusName,
            onOpenRegions = onOpenRegions,
            onOpenSearch = onOpenSearch,
            onPlanRoute = onPlanRoute,
        )
    }
}

val mapFeatureModule: Module = module {
    viewModel { MapViewModel(installedRegions = get(), locationProvider = get(), placeSearch = get()) }
}
