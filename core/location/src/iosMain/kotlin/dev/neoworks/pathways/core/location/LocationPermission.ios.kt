package dev.neoworks.pathways.core.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.darwin.NSObject

@Composable
internal actual fun rememberPlatformPermissionRequester(onResult: () -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val requester = remember { AuthorizationRequester { currentOnResult() } }
    return requester::request
}

/**
 * Owns the `CLLocationManager` that shows the dialog and reports the answer. Needs
 * `NSLocationWhenInUseUsageDescription` in the app's Info.plist (see iosApp/README.md).
 */
private class AuthorizationRequester(private val onChange: () -> Unit) :
    NSObject(),
    CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager()

    init {
        manager.delegate = this
    }

    fun request() = manager.requestWhenInUseAuthorization()

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = onChange()
}
