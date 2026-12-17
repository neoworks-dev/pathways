package dev.neoworks.pathways.feature.search

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The few Phosphor-style glyphs this screen needs, on Phosphor's 256-unit grid (MIT licensed). */
internal object SearchIcons {
    val CaretLeft: ImageVector by lazy {
        glyph("CaretLeft") {
            moveTo(160f, 208f)
            lineTo(80f, 128f)
            lineTo(160f, 48f)
        }
    }

    val X: ImageVector by lazy {
        glyph("X") {
            moveTo(200f, 56f)
            lineTo(56f, 200f)
            moveTo(200f, 200f)
            lineTo(56f, 56f)
        }
    }

    val MapPin: ImageVector by lazy {
        glyph("MapPin") {
            moveTo(208f, 104f)
            curveTo(208f, 176f, 128f, 224f, 128f, 224f)
            curveTo(128f, 224f, 48f, 176f, 48f, 104f)
            arcTo(80f, 80f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 208f, y1 = 104f)
            moveTo(160f, 104f)
            arcTo(32f, 32f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 96f, y1 = 104f)
            arcTo(32f, 32f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 160f, y1 = 104f)
        }
    }

    val MagnifyingGlass: ImageVector by lazy {
        glyph("MagnifyingGlass") {
            moveTo(32f, 112f)
            arcTo(80f, 80f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 192f, y1 = 112f)
            arcTo(80f, 80f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 32f, y1 = 112f)
            moveTo(168.57f, 168.57f)
            lineTo(224f, 224f)
        }
    }
}

private fun glyph(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 256f,
    viewportHeight = 256f,
).path(
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 16f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
    pathBuilder = pathBuilder,
).build()
