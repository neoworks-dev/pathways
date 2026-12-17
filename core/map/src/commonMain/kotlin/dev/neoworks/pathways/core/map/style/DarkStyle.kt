package dev.neoworks.pathways.core.map.style

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Derives a dark map from the light style by inverting the lightness of every colour
 * property, keeping hue and transparency. Text turns light and land turns dark without
 * a second hand-made style to maintain.
 */
internal object DarkStyle {
    // Never pure black or white: keeps the darkest land distinguishable from the lightest labels.
    private const val LIGHTNESS_FLOOR = 0.08
    private const val LIGHTNESS_RANGE = 0.80

    // Fully saturated colours glow on a dark background.
    private const val SATURATION_SCALE = 0.85

    fun convert(layer: JsonObject): JsonObject {
        val paint = layer["paint"] as? JsonObject ?: return layer
        val converted = JsonObject(paint.mapValues { (name, value) -> if (name.endsWith("-color")) convertColors(value) else value })
        return JsonObject(layer + ("paint" to converted))
    }

    /** Converts every colour literal inside a property value: plain, zoom stops or expression. */
    private fun convertColors(value: JsonElement): JsonElement = when (value) {
        is JsonPrimitive -> value.contentOrNull?.takeIf { value.isString }?.let(::convertColor) ?: value
        is JsonArray -> JsonArray(value.map(::convertColors))
        is JsonObject -> JsonObject(value.mapValues { (_, inner) -> convertColors(inner) })
    }

    private fun convertColor(text: String): JsonElement {
        val color = CssColor.parse(text) ?: return JsonPrimitive(text)
        return JsonPrimitive(invert(color).toCss())
    }

    internal fun invert(color: CssColor): CssColor {
        val hsl = color.toHsl()
        val inverted = Hsl(
            hue = hsl.hue,
            saturation = hsl.saturation * SATURATION_SCALE,
            lightness = LIGHTNESS_FLOOR + LIGHTNESS_RANGE * (1 - hsl.lightness),
        )
        return CssColor.fromHsl(inverted, color.alpha)
    }
}
