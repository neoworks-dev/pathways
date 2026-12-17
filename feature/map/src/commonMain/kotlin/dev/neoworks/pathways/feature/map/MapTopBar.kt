package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.map.resources.Res
import dev.neoworks.pathways.feature.map.resources.map_open_regions
import dev.neoworks.pathways.feature.map.resources.map_search_placeholder
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Icon
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.neoShadow
import org.jetbrains.compose.resources.stringResource

/** Over the map: a field-like button that opens search, and a button for the region browser. */
@Composable
internal fun MapTopBar(onOpenSearch: () -> Unit, onOpenRegions: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        SearchBarButton(onOpenSearch, Modifier.weight(1f))
        FloatingSurface(CircleShape) {
            IconButton(
                icon = MapIcons.Layers,
                description = stringResource(Res.string.map_open_regions),
                onClick = onOpenRegions,
                variant = ButtonVariant.Ghost,
            )
        }
    }
}

@Composable
private fun SearchBarButton(onClick: () -> Unit, modifier: Modifier) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .neoShadow(NeoTheme.shadows.overlay, shape)
            .background(colors.surface, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .height(44.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(MapIcons.MagnifyingGlass, contentDescription = null, tint = colors.muted)
        Text(stringResource(Res.string.map_search_placeholder), color = colors.muted, maxLines = 1)
    }
}
