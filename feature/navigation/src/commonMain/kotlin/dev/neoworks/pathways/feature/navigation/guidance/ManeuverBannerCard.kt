package dev.neoworks.pathways.feature.navigation.guidance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.distance_now
import dev.neoworks.pathways.feature.navigation.resources.guidance_arrived
import dev.neoworks.pathways.feature.navigation.resources.guidance_arrived_at
import dev.neoworks.pathways.feature.navigation.resources.guidance_reroute_failed
import dev.neoworks.pathways.feature.navigation.resources.guidance_rerouting
import dev.neoworks.pathways.feature.navigation.resources.guidance_waiting_location
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.pathways.feature.navigation.ui.distanceLabel
import dev.neoworks.pathways.feature.navigation.ui.maneuverPhrase
import dev.neoworks.ui.Card
import dev.neoworks.ui.CardSurface
import dev.neoworks.ui.Icon
import dev.neoworks.ui.LoadingSpinner
import dev.neoworks.ui.NeoInverse
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

private const val NOW_DISTANCE_METERS = 15.0

/**
 * The top banner: the next maneuver with its distance, or what is going on instead (waiting for a
 * position, rerouting, arrival). Dark in both themes so it can be read at a glance in sunlight.
 */
@Composable
internal fun ManeuverBannerCard(state: GuidanceUiState, modifier: Modifier = Modifier) {
    NeoInverse {
        Card(modifier, surface = CardSurface.Elevated) {
            when (state.status) {
                GuidanceStatus.NoRoute -> Unit
                GuidanceStatus.WaitingForLocation -> Notice(stringResource(Res.string.guidance_waiting_location), busy = true)
                GuidanceStatus.Rerouting -> Notice(stringResource(Res.string.guidance_rerouting), busy = true)
                GuidanceStatus.RerouteFailed -> Notice(stringResource(Res.string.guidance_reroute_failed), busy = true)
                GuidanceStatus.Arrived -> Arrival(state.destinationName)
                GuidanceStatus.Navigating -> state.banner?.let { NextManeuver(it) }
            }
        }
    }
}

@Composable
private fun NextManeuver(banner: ManeuverBanner) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(NavigationIcons.forManeuver(banner.maneuver), contentDescription = null, size = 56.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val distance = if (banner.distanceMeters <
                NOW_DISTANCE_METERS
            ) {
                stringResource(Res.string.distance_now)
            } else {
                distanceLabel(banner.distanceMeters)
            }
            Text(distance, style = NeoTypography.Heading)
            Text(
                text = maneuverPhrase(banner.maneuver, banner.streetName, banner.roundaboutExit).text(),
                color = NeoTheme.colors.muted,
                style = NeoTypography.BodyLarge,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun Notice(message: String, busy: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (busy) LoadingSpinner(label = message)
        Text(message, style = NeoTypography.BodyLarge)
    }
}

@Composable
private fun Arrival(destinationName: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(NavigationIcons.forManeuver(Maneuver.Arrive), contentDescription = null, size = 56.dp)
        Text(
            text =
            destinationName?.let { stringResource(Res.string.guidance_arrived_at, it) } ?: stringResource(Res.string.guidance_arrived),
            style = NeoTypography.Title,
            maxLines = 2,
        )
    }
}
