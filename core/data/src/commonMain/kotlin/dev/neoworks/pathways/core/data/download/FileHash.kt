package dev.neoworks.pathways.core.data.download

import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.blackholeSink
import okio.buffer
import okio.use

/** Lowercase hex SHA-256 of the file at [path], read in a streaming fashion (files are hundreds of MB). */
internal fun FileSystem.sha256Hex(path: Path): String {
    val hashing = HashingSink.sha256(blackholeSink())
    source(path).buffer().use { it.readAll(hashing) }
    return hashing.hash.hex()
}
