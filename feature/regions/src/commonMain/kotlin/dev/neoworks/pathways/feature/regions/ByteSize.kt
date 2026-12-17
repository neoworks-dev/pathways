package dev.neoworks.pathways.feature.regions

internal enum class ByteUnit(val bytes: Long) {
    Bytes(1),
    Kilobytes(1_000),
    Megabytes(1_000_000),
    Gigabytes(1_000_000_000),
}

/** A size ready for display: [value] is `41.2` for 41 234 567 bytes, with the [unit] chosen to keep it short. */
internal data class ByteSize(val value: String, val unit: ByteUnit)

/**
 * Splits [bytes] into a number and a unit (decimal, as phones show file sizes).
 * Megabytes and gigabytes get one decimal place; smaller units are whole numbers.
 */
internal fun byteSizeOf(bytes: Long): ByteSize {
    val size = bytes.coerceAtLeast(0)
    val unit = ByteUnit.entries.last { size >= it.bytes - roundingSlack(it.previous()) || it == ByteUnit.Bytes }
    return when (unit) {
        ByteUnit.Bytes -> ByteSize(size.toString(), unit)
        ByteUnit.Kilobytes -> ByteSize(((size + unit.bytes / 2) / unit.bytes).toString(), unit)
        ByteUnit.Megabytes, ByteUnit.Gigabytes -> {
            val tenths = (size * 10 + unit.bytes / 2) / unit.bytes
            ByteSize("${tenths / 10}.${tenths % 10}", unit)
        }
    }
}

private fun ByteUnit.previous(): ByteUnit? = ByteUnit.entries.getOrNull(ordinal - 1)

/**
 * How far below a unit's size a value may be and still round up to it: 999.96 MB displays as
 * "1000.0 MB" otherwise, where "1.0 GB" is meant. [smaller] is the unit the value would be shown in.
 */
private fun roundingSlack(smaller: ByteUnit?): Long = when (smaller) {
    null, ByteUnit.Bytes -> 0
    ByteUnit.Kilobytes -> smaller.bytes / 2
    ByteUnit.Megabytes, ByteUnit.Gigabytes -> smaller.bytes / 20
}
