package dev.neoworks.pathways.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.neoworks.pathways.core.map.FollowMode
import dev.neoworks.pathways.feature.map.resources.Res
import dev.neoworks.pathways.feature.map.resources.map_location_follow_heading
import dev.neoworks.pathways.feature.map.resources.map_location_show
import dev.neoworks.pathways.feature.map.resources.map_location_stop_following
import dev.neoworks.ui.FloatingButton
import org.jetbrains.compose.resources.stringResource

/**
 * The map's main action. Its icon shows the current [mode] and its description says what
 * a tap does next (see [next]).
 */
@Composable
internal fun MyLocationButton(mode: FollowMode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val icon = when (mode) {
        FollowMode.None -> MapIcons.Crosshair
        FollowMode.Position -> MapIcons.CrosshairDot
        FollowMode.Navigation -> MapIcons.NavigationArrow
    }
    val description = when (mode) {
        FollowMode.None -> stringResource(Res.string.map_location_show)
        FollowMode.Position -> stringResource(Res.string.map_location_follow_heading)
        FollowMode.Navigation -> stringResource(Res.string.map_location_stop_following)
    }
    FloatingButton(icon, description, onClick, modifier)
}
