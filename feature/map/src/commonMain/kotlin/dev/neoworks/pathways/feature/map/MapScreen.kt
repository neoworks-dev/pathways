package dev.neoworks.pathways.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.neoworks.pathways.core.location.rememberLocationPermissionRequester
import dev.neoworks.pathways.core.map.FollowMode
import dev.neoworks.pathways.core.map.PathwaysMapState
import dev.neoworks.pathways.core.map.rememberPathwaysMapState
import dev.neoworks.pathways.core.model.GeoPoint
import org.koin.compose.viewmodel.koinViewModel

private const val FOCUS_ZOOM = 16.0
private const val USER_ZOOM = 14.0

/**
 * The home screen: connects [MapViewModel] to [MapContent] and handles what needs the UI —
 * the location permission dialog and moving the camera.
 */
@Composable
internal fun MapScreen(
    focus: GeoPoint?,
    focusName: String?,
    onOpenRegions: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlanRoute: (destination: GeoPoint, name: String?) -> Unit,
    viewModel: MapViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mapState = rememberPathwaysMapState()

    FocusEffect(focus, focusName, mapState, viewModel)
    InitialCameraEffect(state, hasFocus = focus != null, mapState)

    val requestPermission = rememberLocationPermissionRequester()
    var followAfterPermission by remember { mutableStateOf(false) }
    LaunchedEffect(state.locationPermissionGranted, followAfterPermission) {
        if (state.locationPermissionGranted && followAfterPermission) {
            followAfterPermission = false
            mapState.followMode = FollowMode.Position
        }
    }

    MapContent(
        state = state,
        mapState = mapState,
        onOpenSearch = onOpenSearch,
        onOpenRegions = onOpenRegions,
        onMyLocationClick = {
            if (state.locationPermissionGranted) {
                mapState.followMode = mapState.followMode.next()
            } else {
                // Asked on first need, not at startup: follow as soon as the user says yes.
                followAfterPermission = true
                requestPermission()
            }
        },
        onLongPress = viewModel::onLongPress,
        onMapClick = viewModel::dismissSelection,
        onRoute = { place -> onPlanRoute(place.point, place.name) },
    )
}

/** Shows the place the search screen sent us here for, once per navigation. */
@Composable
private fun FocusEffect(focus: GeoPoint?, focusName: String?, mapState: PathwaysMapState, viewModel: MapViewModel) {
    LaunchedEffect(focus, focusName) {
        if (focus == null) return@LaunchedEffect
        viewModel.showPlace(focus, focusName)
        mapState.animateTo(focus, FOCUS_ZOOM)
    }
}

/**
 * Where the camera starts when nothing else decided: on the user, else on the installed regions.
 * Runs once; the user may already be looking somewhere else after a rotation.
 */
@Composable
private fun InitialCameraEffect(state: MapUiState, hasFocus: Boolean, mapState: PathwaysMapState) {
    var positioned by rememberSaveable { mutableStateOf(hasFocus) }
    LaunchedEffect(state.regions) {
        if (positioned || state.regions == RegionsStatus.Loading) return@LaunchedEffect
        positioned = true
        val user = state.userLocation
        val bounds = state.installedBounds
        when {
            user != null -> mapState.animateTo(user.point, USER_ZOOM)
            bounds != null -> mapState.animateTo(bounds)
        }
    }
}
