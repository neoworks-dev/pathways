package dev.neoworks.pathways.core.data.download

import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.openZip
import okio.use

/** Unpacks the routing graph (`routing.zip`) into a directory. */
internal fun FileSystem.extractZip(zip: Path, destination: Path) {
    val archive = openZip(zip)
    val root = "/".toPath()
    createDirectories(destination)
    for (entry in archive.listRecursively(root)) {
        val relative = entry.relativeTo(root)
        // Files come from our own catalog, but never trust an archive to stay inside its folder.
        if (relative.segments.any { it == ".." }) throw IOException("unsafe entry in zip: $entry")
        val target = destination / relative
        if (archive.metadata(entry).isDirectory) {
            createDirectories(target)
        } else {
            target.parent?.let(::createDirectories)
            archive.source(entry).buffer().use { source -> sink(target).buffer().use { it.writeAll(source) } }
        }
    }
}
