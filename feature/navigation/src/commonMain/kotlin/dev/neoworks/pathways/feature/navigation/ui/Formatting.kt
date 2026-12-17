package dev.neoworks.pathways.feature.navigation.ui

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.feature.navigation.guidance.Announcement
import dev.neoworks.pathways.feature.navigation.guidance.AnnouncementStage
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.decimal_separator
import dev.neoworks.pathways.feature.navigation.resources.distance_kilometers
import dev.neoworks.pathways.feature.navigation.resources.distance_meters
import dev.neoworks.pathways.feature.navigation.resources.duration_hours
import dev.neoworks.pathways.feature.navigation.resources.duration_hours_minutes
import dev.neoworks.pathways.feature.navigation.resources.duration_less_than_a_minute
import dev.neoworks.pathways.feature.navigation.resources.duration_minutes
import dev.neoworks.pathways.feature.navigation.resources.spoken_arrived
import dev.neoworks.pathways.feature.navigation.resources.spoken_in_distance
import dev.neoworks.pathways.feature.navigation.resources.spoken_kilometers
import dev.neoworks.pathways.feature.navigation.resources.spoken_kilometers_decimal
import dev.neoworks.pathways.feature.navigation.resources.spoken_meters
import dev.neoworks.pathways.feature.navigation.resources.spoken_rerouting
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** "350 m" or "2.4 km", rounded for reading while moving. */
@Composable
internal fun distanceLabel(meters: Double): String = when (val distance = displayDistance(meters)) {
    is DistanceText.Meters -> stringResource(Res.string.distance_meters, distance.meters)
    is DistanceText.Kilometers -> stringResource(
        Res.string.distance_kilometers,
        distance.format(stringResource(Res.string.decimal_separator)),
    )
}

/** "12 min" or "1 h 5 min". */
@Composable
internal fun durationLabel(seconds: Double): String = when (val duration = displayDuration(seconds)) {
    DurationText.LessThanAMinute -> stringResource(Res.string.duration_less_than_a_minute)
    is DurationText.Minutes -> stringResource(Res.string.duration_minutes, duration.minutes)
    is DurationText.Hours ->
        if (duration.minutes == 0) {
            stringResource(Res.string.duration_hours, duration.hours)
        } else {
            stringResource(Res.string.duration_hours_minutes, duration.hours, duration.minutes)
        }
}

/** The local time of day, "14:35". */
internal fun timeOfDay(epochMillis: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val time = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

/** The words to say for [this], in the language of the app's resources. */
internal suspend fun Announcement.toSpeech(): String = when (this) {
    Announcement.Rerouting -> getString(Res.string.spoken_rerouting)
    Announcement.Arrived -> getString(Res.string.spoken_arrived)
    is Announcement.Maneuver -> {
        val instruction = maneuverPhrase(
            this.instruction.maneuver,
            this.instruction.streetName,
            this.instruction.roundaboutExit,
        ).resolve()
        if (stage ==
            AnnouncementStage.Now
        ) {
            instruction
        } else {
            getString(Res.string.spoken_in_distance, spokenDistanceText(distanceMeters), instruction)
        }
    }
}

private suspend fun spokenDistanceText(meters: Int): String = when (val distance = spokenDistance(meters)) {
    is SpokenDistance.Meters -> getPluralString(Res.plurals.spoken_meters, distance.meters, distance.meters)
    is SpokenDistance.WholeKilometers -> getPluralString(Res.plurals.spoken_kilometers, distance.kilometers, distance.kilometers)
    is SpokenDistance.Kilometers -> getString(
        Res.string.spoken_kilometers_decimal,
        formatTenths(distance.tenths, getString(Res.string.decimal_separator)),
    )
}
