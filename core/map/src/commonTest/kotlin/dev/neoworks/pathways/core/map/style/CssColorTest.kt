package dev.neoworks.pathways.core.map.style

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CssColorTest {
    @Test
    fun parsesHexInAllLengths() {
        assertEquals(CssColor(255, 170, 0), CssColor.parse("#fa0"))
        assertEquals(CssColor(254, 234, 170), CssColor.parse("#feeaaa"))
        assertEquals(CssColor(0, 0, 0, 0.0), CssColor.parse("#00000000"))
    }

    @Test
    fun parsesRgbAndRgbaWithOrWithoutSpaces() {
        assertEquals(CssColor(158, 189, 255), CssColor.parse("rgb(158,189,255)"))
        assertEquals(CssColor(247, 239, 195, 0.5), CssColor.parse("rgba(247, 239, 195, 0.5)"))
    }

    @Test
    fun parsesHsl() {
        assertEquals(CssColor(255, 255, 255), CssColor.parse("hsl(0, 0%, 100%)"))
        assertEquals(CssColor(255, 0, 0, 0.3), CssColor.parse("hsla(0, 100%, 50%, 0.3)"))
    }

    @Test
    fun rejectsEverythingElse() {
        assertNull(CssColor.parse("interpolate"))
        assertNull(CssColor.parse("red"))
        assertNull(CssColor.parse("#12"))
    }

    @Test
    fun hslRoundTripKeepsTheColor() {
        val color = CssColor(52, 103, 77)
        val roundTripped = CssColor.fromHsl(color.toHsl(), color.alpha)
        assertEquals(color, roundTripped)
    }

    @Test
    fun writesCssThatMapLibreParses() {
        assertEquals("rgba(1, 2, 3, 1)", CssColor(1, 2, 3).toCss())
        assertEquals("rgba(1, 2, 3, 0.84)", CssColor(1, 2, 3, 0.84).toCss())
    }

    @Test
    fun invertingSwapsLightAndDarkButKeepsHueAndAlpha() {
        val light = DarkStyle.invert(CssColor(240, 240, 235, 0.7))
        val dark = DarkStyle.invert(CssColor(20, 20, 20))
        assertTrue(light.toHsl().lightness < 0.25)
        assertTrue(dark.toHsl().lightness > 0.75)
        assertEquals(0.7, light.alpha)

        val water = CssColor(158, 189, 255)
        assertEquals(water.toHsl().hue, DarkStyle.invert(water).toHsl().hue, absoluteTolerance = 2.0)
    }
}
