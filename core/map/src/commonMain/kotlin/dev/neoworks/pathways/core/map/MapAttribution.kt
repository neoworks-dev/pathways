package dev.neoworks.pathways.core.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.neoworks.pathways.core.map.resources.Res
import dev.neoworks.pathways.core.map.resources.map_attribution
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import org.jetbrains.compose.resources.stringResource

/** The credit the map data licenses require, drawn in the map's corner. */
@Composable
internal fun MapAttribution(modifier: Modifier = Modifier) {
    val colors = NeoTheme.colors
    Text(
        text = stringResource(Res.string.map_attribution),
        modifier = modifier
            .background(colors.surface.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        color = colors.muted,
        style = TextStyle(fontSize = 10.sp),
    )
}
