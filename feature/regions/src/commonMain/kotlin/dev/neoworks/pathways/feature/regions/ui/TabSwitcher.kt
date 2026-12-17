package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.regions.RegionsTab
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.tab_browse
import dev.neoworks.pathways.feature.regions.resources.tab_downloaded
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonSize
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import org.jetbrains.compose.resources.stringResource

/** Two pills in a track, the selected one filled. */
@Composable
internal fun TabSwitcher(selected: RegionsTab, onSelect: (RegionsTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(NeoTheme.colors.sunken)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RegionsTab.entries.forEach { tab ->
            Button(
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                variant = if (tab == selected) ButtonVariant.Primary else ButtonVariant.Ghost,
                size = ButtonSize.Small,
            ) {
                Text(stringResource(if (tab == RegionsTab.Browse) Res.string.tab_browse else Res.string.tab_downloaded))
            }
        }
    }
}
