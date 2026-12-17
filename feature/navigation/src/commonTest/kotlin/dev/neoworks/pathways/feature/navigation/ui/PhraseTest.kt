package dev.neoworks.pathways.feature.navigation.ui

import dev.neoworks.pathways.core.model.Maneuver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhraseTest {
    @Test
    fun aStreetNameSelectsTheVariantThatNamesIt() {
        val withStreet = maneuverPhrase(Maneuver.Left, "Hauptstraße", null)
        val without = maneuverPhrase(Maneuver.Left, null, null)

        assertEquals("maneuver_left_street", withStreet.resource.key)
        assertEquals(listOf<Any>("Hauptstraße"), withStreet.arguments)
        assertEquals("maneuver_left", without.resource.key)
        assertEquals(emptyList(), without.arguments)
    }

    @Test
    fun aBlankStreetNameCountsAsNone() {
        assertEquals("maneuver_right", maneuverPhrase(Maneuver.Right, "  ", null).resource.key)
    }

    @Test
    fun everyManeuverHasAPhraseWithAndWithoutAStreet() {
        Maneuver.entries.forEach { maneuver ->
            val plain = maneuverPhrase(maneuver, null, null)
            val named = maneuverPhrase(maneuver, "Hauptstraße", null)
            assertTrue(plain.resource.key.startsWith("maneuver_"), "$maneuver: ${plain.resource.key}")
            assertTrue(named.resource.key.startsWith("maneuver_"), "$maneuver: ${named.resource.key}")
        }
    }

    @Test
    fun roundaboutsNameTheExit() {
        val exit = maneuverPhrase(Maneuver.Roundabout, null, 2)
        val exitOnto = maneuverPhrase(Maneuver.Roundabout, "Ringstraße", 3)
        val entering = maneuverPhrase(Maneuver.Roundabout, "Ringstraße", null)

        assertEquals("maneuver_roundabout_exit", exit.resource.key)
        assertEquals(listOf<Any>(2), exit.arguments)
        assertEquals("maneuver_roundabout_exit_street", exitOnto.resource.key)
        assertEquals(listOf<Any>(3, "Ringstraße"), exitOnto.arguments)
        assertEquals("maneuver_roundabout", entering.resource.key)
    }

    @Test
    fun arrivalNeverTakesAStreet() {
        val arrive = maneuverPhrase(Maneuver.Arrive, "Hauptstraße", null)

        assertEquals("maneuver_arrive", arrive.resource.key)
        assertEquals(emptyList(), arrive.arguments)
    }

    @Test
    fun everyManeuverHasAnIcon() {
        Maneuver.entries.forEach { NavigationIcons.forManeuver(it) }
    }
}
