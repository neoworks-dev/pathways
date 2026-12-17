package dev.neoworks.pathways.core.location

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.CoreLocation.kCLLocationAccuracyNearestTenMeters
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** [LocationProvider] on `CLLocationManager`. Permission is asked by [rememberLocationPermissionRequester]. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLocationProvider(private val dispatchers: AppDispatchers) : LocationProvider {
    private val granted = MutableStateFlow(isAuthorized())
    private val lastFix = MutableStateFlow<Location?>(null)

    override val permissionGranted: StateFlow<Boolean> = granted

    override fun refreshPermission() {
        granted.value = isAuthorized()
    }

    override fun locations(highAccuracy: Boolean): Flow<Location> {
        if (!isAuthorized()) return emptyFlow()
        return callbackFlow {
            val delegate = FixDelegate { fix ->
                lastFix.value = fix
                trySend(fix)
            }
            var manager: CLLocationManager? = null
            // CLLocationManager delivers callbacks on the run loop of the thread that created it: use the main one.
            dispatch_async(dispatch_get_main_queue()) {
                manager = CLLocationManager().apply {
                    this.delegate = delegate
                    desiredAccuracy = if (highAccuracy) kCLLocationAccuracyBest else kCLLocationAccuracyNearestTenMeters
                    distanceFilter = if (highAccuracy) kCLDistanceFilterNone else NORMAL_DISTANCE_METERS
                    startUpdatingLocation()
                }
            }
            awaitClose {
                dispatch_async(dispatch_get_main_queue()) {
                    manager?.stopUpdatingLocation()
                    manager?.delegate = null
                }
            }
        }.flowOn(dispatchers.default)
    }

    override suspend fun lastKnown(): Location? {
        if (!isAuthorized()) return null
        return lastFix.value ?: withContext(dispatchers.default) { CLLocationManager().location?.toLocation() }
    }

    private fun isAuthorized(): Boolean = isAuthorized(CLLocationManager.authorizationStatus())

    private companion object {
        const val NORMAL_DISTANCE_METERS = 5.0
    }
}

internal fun isAuthorized(status: CLAuthorizationStatus): Boolean =
    status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways

private class FixDelegate(private val onFix: (Location) -> Unit) :
    NSObject(),
    CLLocationManagerDelegateProtocol {
    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        didUpdateLocations.filterIsInstance<CLLocation>().forEach { onFix(it.toLocation()) }
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) = Unit
}

/** Core Location reports an unknown accuracy, course or speed as a negative number. */
@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toLocation(): Location {
    val (latitude, longitude) = coordinate.useContents { latitude to longitude }
    return Location(
        point = GeoPoint(latitude, longitude),
        accuracyMeters = horizontalAccuracy.takeIf { it >= 0 }?.toFloat(),
        bearingDegrees = course.takeIf { it >= 0 }?.toFloat(),
        speedMetersPerSecond = speed.takeIf { it >= 0 }?.toFloat(),
        timestampMillis = (timestamp.timeIntervalSince1970 * 1000).toLong(),
    )
}
