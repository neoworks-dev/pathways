package dev.neoworks.pathways.core.map.style

import kotlin.math.abs
import kotlin.math.roundToInt

/** A colour as written in a MapLibre style: channels 0..255, [alpha] 0..1. */
internal data class CssColor(val red: Int, val green: Int, val blue: Int, val alpha: Double = 1.0) {
    /** Hue in degrees, saturation and lightness in 0..1. */
    fun toHsl(): Hsl {
        val r = red / CHANNEL_MAX
        val g = green / CHANNEL_MAX
        val b = blue / CHANNEL_MAX
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val lightness = (max + min) / 2
        val delta = max - min
        if (delta == 0.0) return Hsl(0.0, 0.0, lightness)
        val saturation = delta / (1 - abs(2 * lightness - 1))
        val hue = when (max) {
            r -> ((g - b) / delta).mod(6.0)
            g -> (b - r) / delta + 2
            else -> (r - g) / delta + 4
        }
        return Hsl(hue * 60, saturation, lightness)
    }

    /** The form MapLibre parses everywhere: `rgba(r, g, b, a)`. */
    fun toCss(): String = "rgba($red, $green, $blue, ${alpha.toString().removeSuffix(".0")})"

    companion object {
        private const val CHANNEL_MAX = 255.0
        private val HEX = Regex("#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")
        private val RGB = Regex("rgba?\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*(?:,\\s*([\\d.]+)\\s*)?\\)")
        private val HSL = Regex("hsla?\\(\\s*([\\d.]+)\\s*,\\s*([\\d.]+)%\\s*,\\s*([\\d.]+)%\\s*(?:,\\s*([\\d.]+)\\s*)?\\)")

        /** Reads hex, `rgb()`/`rgba()` and `hsl()`/`hsla()` colours; null for anything else (expressions, names). */
        fun parse(text: String): CssColor? {
            val value = text.trim()
            return parseHex(value) ?: parseRgb(value) ?: parseHsl(value)
        }

        fun fromHsl(hsl: Hsl, alpha: Double): CssColor {
            val chroma = (1 - abs(2 * hsl.lightness - 1)) * hsl.saturation
            val sector = hsl.hue.mod(360.0) / 60
            val second = chroma * (1 - abs(sector.mod(2.0) - 1))
            val (r, g, b) = when (sector.toInt()) {
                0 -> Triple(chroma, second, 0.0)
                1 -> Triple(second, chroma, 0.0)
                2 -> Triple(0.0, chroma, second)
                3 -> Triple(0.0, second, chroma)
                4 -> Triple(second, 0.0, chroma)
                else -> Triple(chroma, 0.0, second)
            }
            val offset = hsl.lightness - chroma / 2
            return CssColor(channel(r + offset), channel(g + offset), channel(b + offset), alpha)
        }

        private fun channel(value: Double): Int = (value * CHANNEL_MAX).roundToInt().coerceIn(0, 255)

        private fun parseHex(text: String): CssColor? {
            val digits = HEX.matchEntire(text)?.groupValues?.get(1) ?: return null
            val expanded = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
            val channels = expanded.chunked(2).map { it.toInt(16) }
            return CssColor(channels[0], channels[1], channels[2], channels.getOrNull(3)?.let { it / CHANNEL_MAX } ?: 1.0)
        }

        private fun parseRgb(text: String): CssColor? {
            val groups = RGB.matchEntire(text)?.groupValues ?: return null
            val channels = groups.subList(1, 4).map { it.toInt().coerceIn(0, 255) }
            return CssColor(channels[0], channels[1], channels[2], groups[4].toDoubleOrNull() ?: 1.0)
        }

        private fun parseHsl(text: String): CssColor? {
            val groups = HSL.matchEntire(text)?.groupValues ?: return null
            val hsl = Hsl(
                hue = groups[1].toDoubleOrNull() ?: return null,
                saturation = (groups[2].toDoubleOrNull() ?: return null) / 100,
                lightness = (groups[3].toDoubleOrNull() ?: return null) / 100,
            )
            return fromHsl(hsl, groups[4].toDoubleOrNull() ?: 1.0)
        }
    }
}

internal data class Hsl(val hue: Double, val saturation: Double, val lightness: Double)
