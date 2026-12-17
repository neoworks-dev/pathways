package dev.neoworks.pathways.feature.navigation

import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.feature.navigation.guidance.lShapedRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActiveRouteHolderTest {
    private val holder = ActiveRouteHolder()
    private val active = ActiveRoute(lShapedRoute(), GeoPoint(53.0, 8.8), "Rathaus")

    @Test
    fun startsEmpty() {
        assertNull(holder.active.value)
    }

    @Test
    fun holdsTheRouteUntilCleared() {
        holder.set(active)
        assertEquals(active, holder.active.value)

        holder.clear()
        assertNull(holder.active.value)
    }

    @Test
    fun aNewRouteReplacesTheOldOne() {
        holder.set(active)
        val rerouted = active.copy(route = active.route.copy(durationSeconds = 1.0))

        holder.set(rerouted)

        assertEquals(rerouted, holder.active.value)
    }
}
