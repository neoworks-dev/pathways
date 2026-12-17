package dev.neoworks.pathways.feature.navigation.guidance

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.neoworks.pathways.core.map.FollowMode
import dev.neoworks.pathways.core.map.MapMarker
import dev.neoworks.pathways.core.map.PathwaysMap
import dev.neoworks.pathways.core.map.PathwaysMapState
import dev.neoworks.pathways.core.map.rememberPathwaysMapState
import dev.neoworks.pathways.feature.navigation.platform.KeepScreenOn
import dev.neoworks.pathways.feature.navigation.platform.rememberSpeaker
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.guidance_recenter
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.pathways.feature.navigation.ui.toSpeech
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.IconButton
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun GuidanceScreen(onExit: () -> Unit, viewModel: GuidanceViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val speaker = rememberSpeaker()

    KeepScreenOn()
    LaunchedEffect(viewModel, speaker) {
        viewModel.announcements.collect { announcement -> speaker.speak(announcement.toSpeech()) }
    }
    // Muting also cuts off a sentence that is being spoken.
    LaunchedEffect(state.voiceMuted) {
        if (state.voiceMuted) speaker.stop()
    }
    LaunchedEffect(state.status) {
        if (state.status == GuidanceStatus.NoRoute) onExit()
    }

    GuidanceContent(
        state = state,
        onToggleVoice = viewModel::toggleVoiceMuted,
        onEnd = {
            viewModel.endNavigation()
            onExit()
        },
    )
}

/** Stateless guidance: the map following the traveller, the next maneuver on top and the trip summary below. */
@Composable
internal fun GuidanceContent(state: GuidanceUiState, onToggleVoice: () -> Unit, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val mapState = rememberPathwaysMapState()
    LaunchedEffect(mapState) { mapState.followMode = FollowMode.Navigation }

    Box(modifier.fillMaxSize()) {
        PathwaysMap(
            state = mapState,
            modifier = Modifier.fillMaxSize(),
            route = state.route,
            markers = state.route?.points?.lastOrNull()?.let {
                listOf(MapMarker(DESTINATION_MARKER_ID, it, state.destinationName))
            }.orEmpty(),
            userLocation = state.userLocation,
        )
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            ManeuverBannerCard(state, Modifier.fillMaxWidth())
            Box(Modifier.weight(1f).fillMaxWidth()) {
                RecenterButton(mapState, Modifier.align(Alignment.BottomEnd).padding(bottom = 12.dp))
            }
            TripBar(state, onToggleVoice, onEnd, Modifier.fillMaxWidth())
        }
    }
}

/** Offers to follow the traveller again after the map was moved by hand. */
@Composable
private fun RecenterButton(mapState: PathwaysMapState, modifier: Modifier) {
    if (mapState.followMode == FollowMode.Navigation) return
    IconButton(
        icon = NavigationIcons.Recenter,
        description = stringResource(Res.string.guidance_recenter),
        onClick = { mapState.followMode = FollowMode.Navigation },
        modifier = modifier,
        variant = ButtonVariant.Primary,
    )
}

private const val DESTINATION_MARKER_ID = "destination"
