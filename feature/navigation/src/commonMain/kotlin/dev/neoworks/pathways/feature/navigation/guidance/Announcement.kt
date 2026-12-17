package dev.neoworks.pathways.feature.navigation.guidance

import dev.neoworks.pathways.core.model.RouteInstruction

/** How close the traveller is to a maneuver when it is announced. */
internal enum class AnnouncementStage {
    /** "In 800 metres, turn left onto Hauptstraße": time to get into lane. */
    Early,

    /** "In 150 metres, turn left": the turn is coming up. */
    Approaching,

    /** "Turn left onto Hauptstraße": do it now. */
    Now,
}

/** Something to tell the traveller by voice. Turned into words (in the user's language) by the UI. */
internal sealed interface Announcement {
    /** [instruction] is [distanceMeters] ahead; [distanceMeters] is 0 for [AnnouncementStage.Now]. */
    data class Maneuver(val stage: AnnouncementStage, val instruction: RouteInstruction, val distanceMeters: Int) : Announcement

    /** The traveller left the route and a new one is being worked out. */
    data object Rerouting : Announcement

    data object Arrived : Announcement
}
