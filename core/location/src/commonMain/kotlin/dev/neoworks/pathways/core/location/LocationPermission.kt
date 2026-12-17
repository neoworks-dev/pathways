package dev.neoworks.pathways.core.location

import androidx.compose.runtime.Composable
import org.koin.compose.koinInject

/**
 * Returns a function that asks the user for permission to use their location, showing the
 * system dialog. When the user answers, [LocationProvider.permissionGranted] is refreshed.
 * Calling it when the permission is already granted or permanently denied does nothing visible.
 */
@Composable
fun rememberLocationPermissionRequester(): () -> Unit {
    val provider = koinInject<LocationProvider>()
    return rememberPlatformPermissionRequester(onResult = provider::refreshPermission)
}

/** Shows the platform's location permission dialog and calls [onResult] after the user answered. */
@Composable
internal expect fun rememberPlatformPermissionRequester(onResult: () -> Unit): () -> Unit
