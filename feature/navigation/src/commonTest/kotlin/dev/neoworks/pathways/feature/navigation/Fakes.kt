package dev.neoworks.pathways.feature.navigation

import dev.neoworks.pathways.core.location.LocationProvider
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.RouteRequest
import dev.neoworks.pathways.core.model.RouteResult
import dev.neoworks.pathways.core.routing.RoutingEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A [LocationProvider] the test steers: what it knows, whether it may, and the fixes it delivers. */
internal class FakeLocationProvider(
    permission: Boolean = true,
    var lastKnownLocation: Location? = null,
    /** What granting permission on [refreshPermission] does: set to true to simulate the user allowing it meanwhile. */
    var grantOnRefresh: Boolean = false,
) : LocationProvider {
    private val granted = MutableStateFlow(permission)
    override val permissionGranted: StateFlow<Boolean> = granted

    /** Fixes are emitted by the test with `fixes.emit(...)` once something is collecting. */
    val fixes = MutableSharedFlow<Location>(extraBufferCapacity = 64)

    var refreshCount = 0
        private set

    var highAccuracyRequests = mutableListOf<Boolean>()
        private set

    override fun refreshPermission() {
        refreshCount++
        if (grantOnRefresh) granted.value = true
    }

    fun setPermission(value: Boolean) {
        granted.value = value
    }

    override fun locations(highAccuracy: Boolean): Flow<Location> {
        highAccuracyRequests += highAccuracy
        return fixes
    }

    override suspend fun lastKnown(): Location? = lastKnownLocation
}

/** A [RoutingEngine] that answers with what the test queued and records every request. */
internal class FakeRoutingEngine(var result: RouteResult = RouteResult.NoRoutingData) : RoutingEngine {
    val requests = mutableListOf<RouteRequest>()

    override suspend fun route(request: RouteRequest): RouteResult {
        requests += request
        return result
    }
}
