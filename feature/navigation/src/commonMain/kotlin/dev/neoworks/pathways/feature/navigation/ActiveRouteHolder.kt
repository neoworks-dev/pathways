package dev.neoworks.pathways.feature.navigation

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The route being followed, with where it leads. */
internal data class ActiveRoute(val route: Route, val destination: GeoPoint, val destinationName: String?)

/**
 * The route the user chose in the planner, handed to guidance. A Koin singleton, because the two screens
 * are separate destinations that cannot pass a route as a navigation argument (routes are only plain
 * values in the back stack). Guidance replaces it when it reroutes.
 */
internal class ActiveRouteHolder {
    private val current = MutableStateFlow<ActiveRoute?>(null)

    val active: StateFlow<ActiveRoute?> = current

    fun set(route: ActiveRoute) {
        current.value = route
    }

    fun clear() {
        current.value = null
    }
}
