package dev.neoworks.pathways.core.location

import dev.neoworks.pathways.core.model.Location
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The device's position. Permission is requested by the UI, not here. */
interface LocationProvider {
    val permissionGranted: StateFlow<Boolean>

    /** Re-reads the permission state, e.g. after the UI asked for it. */
    fun refreshPermission()

    /** Fixes while collected; [highAccuracy] for turn-by-turn guidance. Empty without permission. */
    fun locations(highAccuracy: Boolean): Flow<Location>

    suspend fun lastKnown(): Location?
}
