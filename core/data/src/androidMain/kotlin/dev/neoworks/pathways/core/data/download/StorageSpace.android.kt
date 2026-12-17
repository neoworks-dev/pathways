package dev.neoworks.pathways.core.data.download

internal actual fun systemStorageSpace(): StorageSpace = StorageSpace { directory ->
    java.io.File(directory.toString()).usableSpace.takeIf { it > 0 }
}
