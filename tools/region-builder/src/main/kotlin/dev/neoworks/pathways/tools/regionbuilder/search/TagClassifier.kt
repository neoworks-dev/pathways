package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.PlaceCategory

/** What a named OSM element is for search: its [category] and [rank] (higher is more important). */
internal data class Classification(val category: PlaceCategory, val rank: Int)

/** Maps OSM tags to search categories and ranks. Pure functions over a tag map, so they are easy to test. */
internal object TagClassifier {
    /** Towns and villages (`place=*`); null for other values such as `isolated_dwelling`. */
    fun settlement(tags: Map<String, String>): Classification? = when (tags["place"]) {
        "city" -> Classification(PlaceCategory.City, Rank.CITY)
        "town" -> Classification(PlaceCategory.Town, Rank.TOWN)
        "village" -> Classification(PlaceCategory.Village, Rank.VILLAGE)
        "hamlet" -> Classification(PlaceCategory.Village, Rank.HAMLET)
        "suburb", "borough" -> Classification(PlaceCategory.Suburb, Rank.SUBURB)
        "quarter", "neighbourhood" -> Classification(PlaceCategory.Suburb, Rank.NEIGHBOURHOOD)
        else -> null
    }

    /** Shops, food, transport stops, sights and the like. Streets and addresses are not points of interest. */
    fun pointOfInterest(tags: Map<String, String>): Classification? = amenity(tags["amenity"])
        ?: shop(tags["shop"])
        ?: tourism(tags["tourism"])
        ?: transport(tags)
        ?: leisure(tags["leisure"])
        ?: tags["office"]?.let { Classification(PlaceCategory.Other, Rank.OTHER) }
        ?: tags["historic"]?.let { Classification(PlaceCategory.Other, Rank.HISTORIC) }
        ?: tags["healthcare"]?.let { Classification(PlaceCategory.Health, Rank.HEALTH) }

    /** Named roads and paths people navigate to; null for service roads, tracks and non-roads. */
    fun street(tags: Map<String, String>): Classification? {
        val rank = when (tags["highway"]) {
            "motorway", "trunk", "primary" -> Rank.MAJOR_STREET
            "secondary" -> Rank.SECONDARY_STREET
            "tertiary" -> Rank.TERTIARY_STREET
            "residential", "unclassified", "living_street", "pedestrian" -> Rank.LOCAL_STREET
            "footway", "cycleway", "path" -> Rank.PATH
            else -> return null
        }
        return Classification(PlaceCategory.Street, rank)
    }

    private fun amenity(value: String?): Classification? = when (value) {
        null -> null
        in FOOD_AMENITIES -> Classification(PlaceCategory.Food, Rank.FOOD)
        "fuel", "charging_station" -> Classification(PlaceCategory.Fuel, Rank.FUEL)
        "bus_station", "ferry_terminal", "taxi", "bicycle_rental", "car_rental", "car_sharing" ->
            Classification(PlaceCategory.Transport, Rank.TRANSPORT_STOP)
        "parking" -> Classification(PlaceCategory.Transport, Rank.PARKING)
        "hospital", "clinic", "doctors", "dentist", "pharmacy", "veterinary" -> Classification(PlaceCategory.Health, Rank.HEALTH)
        "theatre", "cinema", "arts_centre", "nightclub" -> Classification(PlaceCategory.Leisure, Rank.LEISURE)
        "university", "townhall", "college", "courthouse" -> Classification(PlaceCategory.Other, Rank.INSTITUTION)
        "marketplace" -> Classification(PlaceCategory.Shop, Rank.SHOP)
        else -> Classification(PlaceCategory.Other, Rank.OTHER)
    }

    private fun shop(value: String?): Classification? = when (value) {
        null, "no", "vacant" -> null
        "supermarket", "mall", "department_store" -> Classification(PlaceCategory.Shop, Rank.LARGE_SHOP)
        else -> Classification(PlaceCategory.Shop, Rank.SHOP)
    }

    private fun tourism(value: String?): Classification? = when (value) {
        null -> null
        "hotel", "hostel", "guest_house", "motel", "apartment", "camp_site", "caravan_site", "chalet" ->
            Classification(PlaceCategory.Lodging, Rank.LODGING)
        "attraction", "museum", "gallery", "zoo", "theme_park", "aquarium", "viewpoint" ->
            Classification(PlaceCategory.Leisure, Rank.SIGHT)
        else -> null
    }

    private fun transport(tags: Map<String, String>): Classification? = when {
        tags["aeroway"] == "aerodrome" -> Classification(PlaceCategory.Transport, Rank.AIRPORT)
        tags["railway"] == "station" || tags["public_transport"] == "station" -> Classification(PlaceCategory.Transport, Rank.STATION)
        tags["railway"] in STOP_RAILWAYS -> Classification(PlaceCategory.Transport, Rank.TRANSPORT_STOP)
        tags["highway"] == "bus_stop" -> Classification(PlaceCategory.Transport, Rank.BUS_STOP)
        else -> null
    }

    private fun leisure(value: String?): Classification? = value?.let { Classification(PlaceCategory.Leisure, Rank.LEISURE) }

    private val FOOD_AMENITIES = setOf("restaurant", "cafe", "fast_food", "bar", "pub", "biergarten", "food_court", "ice_cream")
    private val STOP_RAILWAYS = setOf("halt", "tram_stop", "subway_entrance")

    /**
     * `place.rank` is on a 0 to 100 scale, higher meaning more important (docs/REGION_PACKAGES.md): cities,
     * then towns, villages, suburbs, streets, points of interest, and addresses last. The search screen orders
     * matches by it, so these only need to be right relative to each other.
     */
    private object Rank {
        const val CITY = 95
        const val TOWN = 85
        const val VILLAGE = MIN_LOCALITY_RANK
        const val SUBURB = 60
        const val HAMLET = 50
        const val NEIGHBOURHOOD = 45
        const val MAJOR_STREET = 40
        const val SECONDARY_STREET = 38
        const val TERTIARY_STREET = 36
        const val LOCAL_STREET = 34
        const val AIRPORT = 32
        const val STATION = 30
        const val HEALTH = 28
        const val INSTITUTION = 27
        const val SIGHT = 27
        const val LARGE_SHOP = 24
        const val FOOD = 23
        const val LODGING = 23
        const val FUEL = 22
        const val LEISURE = 21
        const val SHOP = 20
        const val PATH = 20
        const val OTHER = 18
        const val HISTORIC = 16
        const val TRANSPORT_STOP = 15
        const val BUS_STOP = 10
        const val PARKING = 8
    }

    /** The lowest rank of a settlement that names the area around it in an address: real villages and up, not hamlets. */
    const val MIN_LOCALITY_RANK = 70

    /** Rank of an address row: below everything with a name of its own. */
    const val ADDRESS_RANK = 4
}
