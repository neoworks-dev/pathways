package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.IOException
import okio.Path

/** Reads the files bundled with the app (Compose resources), by path below `files/map/`. */
internal interface BundledFiles {
    suspend fun read(path: String): ByteArray
}

/**
 * The list of bundled files that MapLibre must read from disk (glyph ranges and sprite
 * sheets): Compose resources cannot be listed, so `assets.txt` names them. Its first line
 * is a version, raised whenever the files change.
 */
internal data class AssetManifest(val version: String, val paths: List<String>) {
    companion object {
        const val FILE = "assets.txt"

        fun parse(text: String): AssetManifest {
            val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
            return AssetManifest(version = lines.firstOrNull().orEmpty(), paths = lines.drop(1))
        }
    }
}

/**
 * MapLibre loads glyphs and sprites by URL, and cannot read Compose resources, so the
 * bundled files are copied once to a directory per manifest version. A `.complete` marker
 * is written last, so an interrupted copy is redone on the next start.
 */
internal class MapAssetInstaller(directories: AppDirectories, private val dispatchers: AppDispatchers, private val bundle: BundledFiles) {
    private val fileSystem = directories.fileSystem

    // The parent of the regions directory is the app's private data root on both platforms.
    private val root: Path = (directories.regions.parent ?: directories.regions) / "map-assets"
    private val mutex = Mutex()
    private var installed: StyleResources? = null

    /** The URLs of the installed files; copies them first if needed. Failures are returned, not thrown. */
    suspend fun install(): Result<StyleResources> = mutex.withLock {
        installed?.let { return@withLock Result.success(it) }
        withContext(dispatchers.io) { runCatchingIo { copyAll() } }.onSuccess { installed = it }
    }

    private suspend fun copyAll(): StyleResources {
        val manifest = AssetManifest.parse(bundle.read(AssetManifest.FILE).decodeToString())
        val directory = root / "v${manifest.version}"
        val marker = directory / COMPLETE_MARKER
        if (!fileSystem.exists(marker)) {
            fileSystem.deleteRecursively(directory)
            fileSystem.createDirectories(directory)
            for (path in manifest.paths) {
                val target = directory / path
                target.parent?.let(fileSystem::createDirectories)
                fileSystem.write(target) { write(bundle.read(path)) }
            }
            fileSystem.write(marker) { writeUtf8(manifest.version) }
        }
        removeOtherVersions(keep = directory)
        return StyleResources(
            spriteUrl = fileUrl((directory / SPRITE).toString()),
            // The braces are MapLibre's placeholders, so they must stay unencoded.
            glyphsUrl = fileUrl((directory / "glyphs").toString()) + "/{fontstack}/{range}.pbf",
        )
    }

    private fun removeOtherVersions(keep: Path) {
        fileSystem.list(root).filter { it != keep }.forEach(fileSystem::deleteRecursively)
    }

    private inline fun <T> runCatchingIo(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: IOException) {
        Result.failure(error)
    }

    private companion object {
        const val COMPLETE_MARKER = ".complete"
        const val SPRITE = "sprite/sprite"
    }
}
