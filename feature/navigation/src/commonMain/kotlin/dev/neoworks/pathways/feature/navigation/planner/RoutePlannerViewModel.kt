package dev.neoworks.pathways.feature.navigation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.core.routing.RoutingEngine
import dev.neoworks.pathways.feature.navigation.ActiveRoute
import dev.neoworks.pathways.feature.navigation.ActiveRouteHolder
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Plans a route from the device position to [destination]: finds the position, asks the routing engine
 * for the chosen travel mode, and offers the result for guidance. Changing the mode plans again.
 */
internal class RoutePlannerViewModel(
    private val destination: GeoPoint,
    destinationName: String?,
    private val locationProvider: LocationProvider,
    private val routingEngine: RoutingEngine,
    private val activeRoute: ActiveRouteHolder,
    private val locationTimeoutMillis: Long = LOCATION_TIMEOUT_MILLIS,
) : ViewModel() {
    private val mutableState = MutableStateFlow(RoutePlannerUiState(destination, destinationName))
    val uiState: StateFlow<RoutePlannerUiState> = mutableState.asStateFlow()

    private var start: GeoPoint? = null
    private var planning: Job? = null

    init {
        plan()
    }

    fun onModeSelected(mode: TravelMode) {
        if (mode == mutableState.value.mode) return
        mutableState.update { it.copy(mode = mode) }
        plan()
    }

    /** Looks for the position and the route again, after a failure. */
    fun retry() {
        start = null
        plan()
    }

    fun toggleSteps() {
        mutableState.update { it.copy(showSteps = !it.showSteps) }
    }

    /** Hands the planned route to guidance. Returns false if there is none (nothing to navigate). */
    fun startGuidance(): Boolean {
        val state = mutableState.value
        val route = state.route ?: return false
        activeRoute.set(ActiveRoute(route, destination, state.destinationName))
        return true
    }

    private fun plan() {
        planning?.cancel()
        planning = viewModelScope.launch {
            val from = start ?: locate()
            if (from == null) {
                setStatus(PlannerStatus.Failed(PlannerFailure.NoLocation))
                return@launch
            }
            start = from
            setStatus(PlannerStatus.Routing)
            val result = routingEngine.route(RouteRequest(from, destination, mode = mutableState.value.mode))
            setStatus(result.toStatus())
        }
    }

    /** The last known position if there is one, else the first fix that arrives within the timeout. */
    private suspend fun locate(): GeoPoint? {
        setStatus(PlannerStatus.Locating)
        if (!locationProvider.permissionGranted.value) locationProvider.refreshPermission()
        if (!locationProvider.permissionGranted.value) return null
        return locationProvider.lastKnown()?.point
            ?: withTimeoutOrNull(locationTimeoutMillis) { locationProvider.locations(highAccuracy = false).firstOrNull() }?.point
    }

    private fun setStatus(status: PlannerStatus) {
        mutableState.update { it.copy(status = status, showSteps = if (status is PlannerStatus.Ready) it.showSteps else false) }
    }

    private fun RouteResult.toStatus(): PlannerStatus = when (this) {
        is RouteResult.Success -> PlannerStatus.Ready(route)
        RouteResult.NoRoutingData -> PlannerStatus.Failed(PlannerFailure.NoRoutingData)
        RouteResult.PointNotRoutable -> PlannerStatus.Failed(PlannerFailure.PointNotRoutable)
        RouteResult.NoPathFound -> PlannerStatus.Failed(PlannerFailure.NoPathFound)
        is RouteResult.Error -> PlannerStatus.Failed(PlannerFailure.Error(message))
    }

    private companion object {
        const val LOCATION_TIMEOUT_MILLIS = 10_000L
    }
}
