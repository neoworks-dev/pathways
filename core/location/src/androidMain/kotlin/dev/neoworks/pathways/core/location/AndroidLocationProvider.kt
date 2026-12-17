package dev.neoworks.pathways.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import android.location.Location as AndroidLocation

/**
 * [LocationProvider] on the platform's `LocationManager`, so the app needs no Google Play
 * Services and stays installable from F-Droid. GPS and network fixes are merged with
 * [isBetterThan].
 */
internal class AndroidLocationProvider(private val context: Context, private val dispatchers: AppDispatchers) : LocationProvider {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val granted = MutableStateFlow(hasAnyPermission())

    override val permissionGranted: StateFlow<Boolean> = granted

    override fun refreshPermission() {
        granted.value = hasAnyPermission()
    }

    override fun locations(highAccuracy: Boolean): Flow<Location> {
        if (!hasAnyPermission()) return emptyFlow()
        return callbackFlow {
            var best: Location? = null
            val listener = FixListener { fix ->
                if (fix.isBetterThan(best)) {
                    best = fix
                    trySend(fix)
                }
            }
            val minTimeMillis = if (highAccuracy) HIGH_ACCURACY_INTERVAL_MILLIS else NORMAL_INTERVAL_MILLIS
            val minDistanceMeters = if (highAccuracy) 0f else NORMAL_DISTANCE_METERS
            val registered = try {
                availableProviders().onEach { provider ->
                    locationManager.requestLocationUpdates(provider, minTimeMillis, minDistanceMeters, listener, Looper.getMainLooper())
                }
            } catch (_: SecurityException) {
                // Permission revoked while collecting: end the flow like "no permission".
                refreshPermission()
                emptyList()
            }
            if (registered.isEmpty()) close()
            awaitClose { locationManager.removeUpdates(listener) }
        }.flowOn(dispatchers.default)
    }

    override suspend fun lastKnown(): Location? = withContext(dispatchers.default) {
        availableProviders()
            .mapNotNull { provider ->
                try {
                    locationManager.getLastKnownLocation(provider)?.toLocation()
                } catch (_: SecurityException) {
                    null
                }
            }
            .fold<Location, Location?>(null) { best, fix -> if (fix.isBetterThan(best)) fix else best }
    }

    /** GPS needs the fine permission; network and passive work with the coarse one too. */
    private fun availableProviders(): List<String> {
        val wanted = buildList {
            if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        return wanted.filter { it in locationManager.allProviders }
    }

    private fun hasAnyPermission(): Boolean =
        hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) || hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val HIGH_ACCURACY_INTERVAL_MILLIS = 1_000L
        const val NORMAL_INTERVAL_MILLIS = 2_000L
        const val NORMAL_DISTANCE_METERS = 5f
    }
}

/** A `LocationListener` that implements every method, because the status callback is abstract below API 30. */
private class FixListener(private val onFix: (Location) -> Unit) : LocationListener {
    override fun onLocationChanged(location: AndroidLocation) = onFix(location.toLocation())

    @Deprecated("Called only below API 29, never with useful information")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit
}

private fun AndroidLocation.toLocation(): Location = Location(
    point = GeoPoint(latitude, longitude),
    accuracyMeters = if (hasAccuracy()) accuracy else null,
    bearingDegrees = if (hasBearing()) bearing else null,
    speedMetersPerSecond = if (hasSpeed()) speed else null,
    timestampMillis = time,
)
