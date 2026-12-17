package dev.neoworks.pathways.tools.regionbuilder.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddressFormatterTest {
    private fun tags(vararg pairs: Pair<String, String>) = AddressTags.from(mapOf(*pairs))

    @Test
    fun `reads street, number and city`() {
        val address = tags("addr:street" to "Obernstraße", "addr:housenumber" to "12", "addr:city" to "Bremen")

        assertTrue(address.isHouseAddress)
        assertEquals("Obernstraße 12", houseAddressName(address))
        assertEquals("Obernstraße 12, Bremen", displayAddress(address, locality = address.city))
    }

    @Test
    fun `villages without streets use the place name`() {
        val address = tags("addr:place" to "Am Deich", "addr:housenumber" to "3")

        assertEquals("Am Deich 3", houseAddressName(address))
    }

    @Test
    fun `a number without a street is no address`() {
        assertFalse(tags("addr:housenumber" to "3").isHouseAddress)
        assertFalse(tags("addr:street" to "Obernstraße").isHouseAddress)
    }

    @Test
    fun `blank values count as missing`() {
        assertFalse(tags("addr:street" to "  ", "addr:housenumber" to "3").isHouseAddress)
    }

    @Test
    fun `display address falls back to the locality or nothing`() {
        val none = tags()

        assertEquals("Bremen", displayAddress(none, "Bremen"))
        assertNull(displayAddress(none, null))
    }

    @Test
    fun `display address without a number shows the street`() {
        assertEquals("Obernstraße, Bremen", displayAddress(tags("addr:street" to "Obernstraße"), "Bremen"))
    }
}
