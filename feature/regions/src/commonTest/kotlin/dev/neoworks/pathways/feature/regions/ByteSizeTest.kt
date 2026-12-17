package dev.neoworks.pathways.feature.regions

import kotlin.test.Test
import kotlin.test.assertEquals

class ByteSizeTest {
    private fun size(bytes: Long) = byteSizeOf(bytes).let { "${it.value} ${it.unit}" }

    @Test
    fun `megabytes and gigabytes get one decimal`() {
        assertEquals("41.2 Megabytes", size(41_234_567))
        assertEquals("4.0 Gigabytes", size(4_000_000_000))
        assertEquals("1.5 Gigabytes", size(1_549_999_999))
    }

    @Test
    fun `small sizes are whole numbers`() {
        assertEquals("0 Bytes", size(0))
        assertEquals("999 Bytes", size(999))
        assertEquals("1 Kilobytes", size(1_000))
        assertEquals("412 Kilobytes", size(412_345))
    }

    @Test
    fun `values just below a unit round up to the next one`() {
        assertEquals("999 Kilobytes", size(999_499))
        assertEquals("1.0 Megabytes", size(999_500))
        assertEquals("999.9 Megabytes", size(999_949_999))
        assertEquals("1.0 Gigabytes", size(999_950_000))
    }

    @Test
    fun `negative sizes count as zero`() {
        assertEquals("0 Bytes", size(-5))
    }
}
