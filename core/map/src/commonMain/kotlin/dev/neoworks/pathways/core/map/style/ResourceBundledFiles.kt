package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.map.resources.Res
import okio.IOException
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.MissingResourceException

/** [BundledFiles] backed by `composeResources/files/map/`. */
@OptIn(ExperimentalResourceApi::class)
internal object ResourceBundledFiles : BundledFiles {
    override suspend fun read(path: String): ByteArray = try {
        Res.readBytes("files/map/$path")
    } catch (error: MissingResourceException) {
        throw IOException("Missing bundled map file: $path", error)
    }
}
