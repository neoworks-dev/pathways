package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.map.resources.Res
import dev.neoworks.pathways.feature.map.resources.map_empty_action
import dev.neoworks.pathways.feature.map.resources.map_empty_body
import dev.neoworks.pathways.feature.map.resources.map_empty_title
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Card
import dev.neoworks.ui.CardSurface
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.neoShadow
import dev.neoworks.ui.tokens.NeoRadius
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** Shown while no region is installed: the map has nothing to draw until the user downloads one. */
@Composable
internal fun EmptyRegionsCard(onOpenRegions: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.neoShadow(NeoTheme.shadows.overlay, RoundedCornerShape(NeoRadius.Card)),
        surface = CardSurface.Elevated,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.map_empty_title), style = NeoTypography.Title)
                Text(stringResource(Res.string.map_empty_body), color = NeoTheme.colors.muted)
            }
            Button(onClick = onOpenRegions, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Primary) {
                Text(stringResource(Res.string.map_empty_action))
            }
        }
    }
}
