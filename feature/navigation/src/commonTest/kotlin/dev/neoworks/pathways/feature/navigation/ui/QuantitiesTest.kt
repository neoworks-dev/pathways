package dev.neoworks.pathways.feature.navigation.ui

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

class QuantitiesTest {
    @Test
    fun shortDistancesRoundToTenMeters() {
        assertEquals(DistanceText.Meters(0), displayDistance(3.0))
        assertEquals(DistanceText.Meters(20), displayDistance(17.0))
        assertEquals(DistanceText.Meters(240), displayDistance(237.0))
        assertEquals(DistanceText.Meters(990), displayDistance(994.0))
    }

    @Test
    fun aKilometerAndMoreIsShownInKilometers() {
        assertEquals(DistanceText.Kilometers(10), displayDistance(995.0))
        assertEquals(DistanceText.Kilometers(12), displayDistance(1_240.0))
        assertEquals(DistanceText.Kilometers(95), displayDistance(9_480.0))
    }

    @Test
    fun beyondTenKilometersItIsWholeKilometers() {
        assertEquals(DistanceText.Kilometers(100), displayDistance(10_040.0))
        assertEquals(DistanceText.Kilometers(130), displayDistance(12_800.0))
        assertEquals(DistanceText.Kilometers(1230), displayDistance(123_000.0))
    }

    @Test
    fun negativeDistancesCountAsZero() {
        assertEquals(DistanceText.Meters(0), displayDistance(-4.0))
    }

    @Test
    fun kilometersAreFormattedWithTheLocalSeparator() {
        assertEquals("1.2", DistanceText.Kilometers(12).format("."))
        assertEquals("1,2", DistanceText.Kilometers(12).format(","))
        assertEquals("2", DistanceText.Kilometers(20).format(","))
        assertEquals("13", DistanceText.Kilometers(130).format(","))
        assertEquals("0,5", DistanceText.Kilometers(5).format(","))
    }

    @Test
    fun durationsRoundToMinutes() {
        assertEquals(DurationText.LessThanAMinute, displayDuration(10.0))
        assertEquals(DurationText.Minutes(1), displayDuration(30.0))
        assertEquals(DurationText.Minutes(2), displayDuration(100.0))
        assertEquals(DurationText.Minutes(59), displayDuration(3_540.0))
    }

    @Test
    fun anHourOrMoreIsShownInHoursAndMinutes() {
        assertEquals(DurationText.Hours(1, 0), displayDuration(3_600.0))
        assertEquals(DurationText.Hours(1, 5), displayDuration(3_900.0))
        assertEquals(DurationText.Hours(26, 3), displayDuration(26 * 3600.0 + 180.0))
    }

    @Test
    fun spokenDistancesUseMetersBelowAKilometer() {
        assertEquals(SpokenDistance.Meters(300), spokenDistance(300))
        assertEquals(SpokenDistance.Meters(950), spokenDistance(950))
    }

    @Test
    fun spokenKilometersAreWholeOrWithOneDecimal() {
        assertEquals(SpokenDistance.WholeKilometers(1), spokenDistance(1_000))
        assertEquals(SpokenDistance.Kilometers(12), spokenDistance(1_200))
        assertEquals(SpokenDistance.WholeKilometers(2), spokenDistance(2_000))
        assertEquals(SpokenDistance.Kilometers(25), spokenDistance(2_500))
    }

    @Test
    fun tenthsFormatWithoutATrailingZero() {
        assertEquals("3", formatTenths(30, "."))
        assertEquals("3.4", formatTenths(34, "."))
    }

    @Test
    fun timeOfDayIsTwentyFourHourWithLeadingZeros() {
        // 2026-12-01 09:05 UTC.
        val epochMillis = 1_796_115_900_000L

        assertEquals("09:05", timeOfDay(epochMillis, TimeZone.UTC))
        assertEquals("10:05", timeOfDay(epochMillis, TimeZone.of("Europe/Berlin")))
    }
}
