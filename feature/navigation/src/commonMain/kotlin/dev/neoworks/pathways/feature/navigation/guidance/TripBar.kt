package dev.neoworks.pathways.feature.navigation.guidance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.guidance_done
import dev.neoworks.pathways.feature.navigation.resources.guidance_end
import dev.neoworks.pathways.feature.navigation.resources.guidance_mute
import dev.neoworks.pathways.feature.navigation.resources.guidance_trip_summary
import dev.neoworks.pathways.feature.navigation.resources.guidance_unmute
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.pathways.feature.navigation.ui.distanceLabel
import dev.neoworks.pathways.feature.navigation.ui.durationLabel
import dev.neoworks.pathways.feature.navigation.ui.timeOfDay
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Card
import dev.neoworks.ui.CardSurface
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The bottom bar: time and distance left, arrival time, the voice switch and the button that ends the trip. */
@Composable
internal fun TripBar(state: GuidanceUiState, onToggleVoice: () -> Unit, onEnd: () -> Unit, modifier: Modifier = Modifier) {
    val arrived = state.status == GuidanceStatus.Arrived
    Card(modifier, surface = CardSurface.Elevated) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (!arrived) Remaining(state)
            }
            IconButton(
                icon = if (state.voiceMuted) NavigationIcons.VolumeOff else NavigationIcons.VolumeOn,
                description = stringResource(if (state.voiceMuted) Res.string.guidance_unmute else Res.string.guidance_mute),
                onClick = onToggleVoice,
                variant = ButtonVariant.Surface,
            )
            if (arrived) {
                Button(onClick = onEnd, variant = ButtonVariant.Primary) { Text(stringResource(Res.string.guidance_done)) }
            } else {
                Button(onClick = onEnd, variant = ButtonVariant.Danger) { Text(stringResource(Res.string.guidance_end)) }
            }
        }
    }
}

@Composable
private fun Remaining(state: GuidanceUiState) {
    Text(durationLabel(state.remainingSeconds), style = NeoTypography.Title)
    val distance = distanceLabel(state.remainingMeters)
    Text(
        text = state.arrivalEpochMillis?.let { stringResource(Res.string.guidance_trip_summary, distance, timeOfDay(it)) } ?: distance,
        color = NeoTheme.colors.muted,
        style = NeoTypography.Caption,
    )
}
