package dev.neoworks.pathways.core.map.style

private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~/"
private const val HEX_DIGITS = "0123456789ABCDEF"

/**
 * `file://` URL for an absolute [path]. Characters outside the URL-safe set are
 * percent-encoded because iOS paths contain spaces ("Application Support") and
 * MapLibre decodes file URLs.
 */
internal fun fileUrl(path: String): String {
    val encoded = buildString {
        for (byte in path.encodeToByteArray()) {
            val char = (byte.toInt() and 0xFF).toChar()
            if (char in UNRESERVED) {
                append(char)
            } else {
                append('%')
                append(HEX_DIGITS[(byte.toInt() shr 4) and 0xF])
                append(HEX_DIGITS[byte.toInt() and 0xF])
            }
        }
    }
    return "file://$encoded"
}
