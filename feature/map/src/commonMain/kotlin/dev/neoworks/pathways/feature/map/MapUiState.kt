package dev.neoworks.pathways.feature.map

import androidx.compose.runtime.Immutable
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.Location
import dev.neoworks.pathways.core.model.Place

/** Whether the map has anything to draw. */
internal enum class RegionsStatus {
    /** The installed regions are not read yet; showing the empty state now would flash. */
    Loading,

    /** No region is installed: offer to download one. */
    None,

    Available,
}

/** The place the user is looking at: found by search or picked with a long press. */
@Immutable
internal data class SelectedPlace(
    val point: GeoPoint,
    /** The place's name; null for a bare point on the map. */
    val name: String?,
    val address: String?,
    /** The reverse lookup of [name] and [address] is still running. */
    val resolving: Boolean,
) {
    /** What the lookup found at [point]: [name] stays when it was given, e.g. by a search result. */
    fun resolvedWith(place: Place?): SelectedPlace {
        if (place == null) return copy(resolving = false)
        val sameAsKnownName = name == null || name.equals(place.name, ignoreCase = true)
        return copy(
            name = name ?: place.name,
            // A different place nearby must not lend its address to a named place.
            address = if (sameAsKnownName) place.address else null,
            resolving = false,
        )
    }
}

@Immutable
internal data class MapUiState(
    val regions: RegionsStatus = RegionsStatus.Loading,
    /** Bounds of all installed regions, to show them when the user's position is unknown. */
    val installedBounds: BoundingBox? = null,
    val locationPermissionGranted: Boolean = false,
    val userLocation: Location? = null,
    val selected: SelectedPlace? = null,
)
