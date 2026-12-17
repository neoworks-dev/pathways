package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route
import kotlin.math.roundToInt

/**
 * Decides when to speak the next maneuver, as the traveller approaches it: early, approaching and at the
 * maneuver, each once. The distances scale with speed ([AnnouncementDistances]).
 *
 * When a maneuver comes into range already close (a short leg, or right after another turn) the stages
 * it has already passed are skipped, and only the most urgent is spoken, so "in 800 m", "in 200 m" and
 * "now" never come in a burst. Plain "continue" instructions (a street changing its name) and the start
 * are not announced; arrival is announced by the caller.
 */
internal class AnnouncementPlanner(private val route: Route) {
    private val spokenStages = mutableMapOf<Int, AnnouncementStage>()

    /** The announcement due at this [progress] and [speedMetersPerSecond], or null. */
    fun plan(progress: RouteProgress, speedMetersPerSecond: Float?): Announcement? {
        val index = progress.nextInstructionIndex ?: return null
        val instruction = route.instructions[index]
        if (instruction.maneuver == Maneuver.Depart || instruction.maneuver == Maneuver.Continue) return null

        val distances = AnnouncementDistances.forSpeed(route.mode, speedMetersPerSecond)
        val reached =
            AnnouncementStage.entries.lastOrNull { progress.distanceToNextInstructionMeters <= distances.thresholdOf(it) } ?: return null
        // At the destination the arrival announcement says it; "arrive now" would repeat it.
        if (instruction.maneuver == Maneuver.Arrive && reached == AnnouncementStage.Now) return null

        val alreadySpoken = spokenStages[index]
        if (alreadySpoken != null && alreadySpoken >= reached) return null
        spokenStages[index] = reached
        val distance = if (reached == AnnouncementStage.Now) 0 else roundForSpeech(progress.distanceToNextInstructionMeters)
        return Announcement.Maneuver(reached, instruction, distance)
    }

    companion object {
        private const val NEAREST_TEN = 10
        private const val NEAREST_FIFTY = 50
        private const val NEAREST_HUNDRED = 100
        private const val FIFTY_LIMIT = 100.0
        private const val HUNDRED_LIMIT = 1000.0

        /** Rounds a distance the way people say it: to 10 m below 100 m, to 50 m below a kilometre, then to 100 m. */
        fun roundForSpeech(meters: Double): Int {
            val step = when {
                meters < FIFTY_LIMIT -> NEAREST_TEN
                meters < HUNDRED_LIMIT -> NEAREST_FIFTY
                else -> NEAREST_HUNDRED
            }
            return ((meters / step).roundToInt() * step).coerceAtLeast(NEAREST_TEN)
        }
    }
}
