package dev.neoworks.pathways.core.data.download

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber

@OptIn(ExperimentalForeignApi::class)
internal actual fun systemStorageSpace(): StorageSpace = StorageSpace { directory ->
    val attributes = NSFileManager.defaultManager.attributesOfFileSystemForPath(directory.toString(), error = null)
    (attributes?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue
}
