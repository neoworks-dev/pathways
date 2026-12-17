package dev.neoworks.pathways.core.data.catalog

import dev.neoworks.pathways.core.common.AppDirectories
import okio.IOException
import okio.Path

/**
 * The last catalog text received, so browsing works offline. It is kept as
 * text and parsed again on load, so a changed catalog URL still resolves file URLs correctly.
 */
internal class CatalogCache(private val directories: AppDirectories) {
    private val fileSystem get() = directories.fileSystem

    // `downloads` is the app's disposable storage: if the system clears it, the next refresh refills it.
    private val file: Path get() = directories.downloads / FILE_NAME

    fun read(): String? = try {
        if (fileSystem.exists(file)) fileSystem.read(file) { readUtf8() } else null
    } catch (_: IOException) {
        null
    }

    /** Replaces the cache atomically, so a crash never leaves half a catalog behind. */
    fun write(text: String) {
        try {
            fileSystem.createDirectories(directories.downloads)
            val temporary = directories.downloads / "$FILE_NAME.tmp"
            fileSystem.write(temporary) { writeUtf8(text) }
            fileSystem.atomicMove(temporary, file)
        } catch (_: IOException) {
            // The cache is an optimization; failing to write it must not fail the refresh.
        }
    }

    private companion object {
        const val FILE_NAME = "catalog.json"
    }
}
