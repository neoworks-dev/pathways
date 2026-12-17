package dev.neoworks.pathways.core.model

/** A place found by search, from one installed region's index. */
data class Place(
    /** OSM element id, e.g. `n123` (node), `w45` (way), `r6` (relation). */
    val osmId: String,
    val name: String,
    val category: PlaceCategory,
    val location: GeoPoint,
    /** Street, house number and city where known, ready to display. */
    val address: String?,
    val regionId: RegionId,
)

enum class PlaceCategory {
    City,
    Town,
    Village,
    Suburb,
    Street,
    Address,
    Food,
    Shop,
    Transport,
    Fuel,
    Lodging,
    Health,
    Leisure,
    Other,
}
