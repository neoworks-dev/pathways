package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.neoShadow

/** An opaque surface with the theme's overlay shadow: controls need it to stay readable over the map. */
@Composable
internal fun FloatingSurface(shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.neoShadow(NeoTheme.shadows.overlay, shape).background(NeoTheme.colors.surface, shape)) {
        content()
    }
}
