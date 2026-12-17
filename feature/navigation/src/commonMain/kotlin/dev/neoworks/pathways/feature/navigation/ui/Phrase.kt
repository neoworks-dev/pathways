package dev.neoworks.pathways.feature.navigation.ui

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.maneuver_arrive
import dev.neoworks.pathways.feature.navigation.resources.maneuver_continue
import dev.neoworks.pathways.feature.navigation.resources.maneuver_continue_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_depart
import dev.neoworks.pathways.feature.navigation.resources.maneuver_depart_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_keep_left
import dev.neoworks.pathways.feature.navigation.resources.maneuver_keep_left_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_keep_right
import dev.neoworks.pathways.feature.navigation.resources.maneuver_keep_right_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_left
import dev.neoworks.pathways.feature.navigation.resources.maneuver_left_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_right
import dev.neoworks.pathways.feature.navigation.resources.maneuver_right_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_roundabout
import dev.neoworks.pathways.feature.navigation.resources.maneuver_roundabout_exit
import dev.neoworks.pathways.feature.navigation.resources.maneuver_roundabout_exit_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_sharp_left
import dev.neoworks.pathways.feature.navigation.resources.maneuver_sharp_left_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_sharp_right
import dev.neoworks.pathways.feature.navigation.resources.maneuver_sharp_right_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_slight_left
import dev.neoworks.pathways.feature.navigation.resources.maneuver_slight_left_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_slight_right
import dev.neoworks.pathways.feature.navigation.resources.maneuver_slight_right_street
import dev.neoworks.pathways.feature.navigation.resources.maneuver_u_turn
import dev.neoworks.pathways.feature.navigation.resources.maneuver_u_turn_street
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * A localized sentence still to be filled in: a string resource and its arguments. The same phrase is
 * shown on screen ([text]) and spoken ([resolve]), where the first needs composition and the second does not.
 */
internal class Phrase(val resource: StringResource, val arguments: List<Any> = emptyList()) {
    @Composable
    fun text(): String = stringResource(resource, *arguments.toTypedArray())

    suspend fun resolve(): String = getString(resource, *arguments.toTypedArray())
}

/** The instruction for a maneuver: "Turn left onto Hauptstraße", or "Turn left" if the street has no name. */
internal fun maneuverPhrase(maneuver: Maneuver, streetName: String?, roundaboutExit: Int?): Phrase {
    val street = streetName?.takeIf { it.isNotBlank() }
    val resource = when (maneuver) {
        Maneuver.Depart -> choose(street, Res.string.maneuver_depart, Res.string.maneuver_depart_street)
        Maneuver.Continue -> choose(street, Res.string.maneuver_continue, Res.string.maneuver_continue_street)
        Maneuver.SlightLeft -> choose(street, Res.string.maneuver_slight_left, Res.string.maneuver_slight_left_street)
        Maneuver.Left -> choose(street, Res.string.maneuver_left, Res.string.maneuver_left_street)
        Maneuver.SharpLeft -> choose(street, Res.string.maneuver_sharp_left, Res.string.maneuver_sharp_left_street)
        Maneuver.SlightRight -> choose(street, Res.string.maneuver_slight_right, Res.string.maneuver_slight_right_street)
        Maneuver.Right -> choose(street, Res.string.maneuver_right, Res.string.maneuver_right_street)
        Maneuver.SharpRight -> choose(street, Res.string.maneuver_sharp_right, Res.string.maneuver_sharp_right_street)
        Maneuver.UTurn -> choose(street, Res.string.maneuver_u_turn, Res.string.maneuver_u_turn_street)
        Maneuver.KeepLeft -> choose(street, Res.string.maneuver_keep_left, Res.string.maneuver_keep_left_street)
        Maneuver.KeepRight -> choose(street, Res.string.maneuver_keep_right, Res.string.maneuver_keep_right_street)
        Maneuver.Arrive -> return Phrase(Res.string.maneuver_arrive)
        Maneuver.Roundabout -> return roundaboutPhrase(street, roundaboutExit)
    }
    return Phrase(resource, listOfNotNull(street))
}

private fun roundaboutPhrase(street: String?, exit: Int?): Phrase = when {
    exit == null -> Phrase(Res.string.maneuver_roundabout)
    street == null -> Phrase(Res.string.maneuver_roundabout_exit, listOf(exit))
    else -> Phrase(Res.string.maneuver_roundabout_exit_street, listOf(exit, street))
}

private fun choose(street: String?, plain: StringResource, withStreet: StringResource): StringResource = if (street ==
    null
) {
    plain
} else {
    withStreet
}
