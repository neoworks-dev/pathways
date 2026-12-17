package dev.neoworks.pathways.tools.regionbuilder.search

/** The address tags of an OSM element. */
internal data class AddressTags(val street: String?, val houseNumber: String?, val city: String?) {
    /** An address search can find: a house number on a street (or, in villages, on a place name). */
    val isHouseAddress: Boolean get() = street != null && houseNumber != null

    companion object {
        fun from(tags: Map<String, String>): AddressTags = AddressTags(
            street = (tags["addr:street"] ?: tags["addr:place"])?.trim()?.takeIf { it.isNotEmpty() },
            houseNumber = tags["addr:housenumber"]?.trim()?.takeIf { it.isNotEmpty() },
            city = (tags["addr:city"] ?: tags["addr:town"] ?: tags["addr:village"])?.trim()?.takeIf { it.isNotEmpty() },
        )
    }
}

/** `Obernstraße 12`, the name of an address row (street first, as in Germany and most of Europe). */
internal fun houseAddressName(address: AddressTags): String = "${address.street} ${address.houseNumber}"

/**
 * The display string shown under a result: the house address if known, then the locality,
 * e.g. `Obernstraße 12, Bremen`. Null when there is nothing to show.
 */
internal fun displayAddress(address: AddressTags, locality: String?): String? {
    val line = when {
        address.street != null && address.houseNumber != null -> houseAddressName(address)
        else -> address.street
    }
    return listOfNotNull(line, locality).joinToString(", ").takeIf { it.isNotEmpty() }
}
