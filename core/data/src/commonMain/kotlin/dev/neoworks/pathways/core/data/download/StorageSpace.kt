package dev.neoworks.pathways.core.data.download

import okio.Path

/** Free space on the volume holding a directory; a seam so tests can pretend the disk is full. */
internal fun interface StorageSpace {
    /** Bytes available to this app on the volume of [directory], or null if the platform can't tell. */
    fun freeBytes(directory: Path): Long?
}

internal expect fun systemStorageSpace(): StorageSpace
