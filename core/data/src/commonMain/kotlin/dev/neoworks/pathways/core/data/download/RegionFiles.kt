package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.IOException
import okio.Path

/**
 * Where region files live and how they get there. Knows the on-disk layout of
 * docs/REGION_PACKAGES.md, nothing about the network or the database.
 *
 * A region's directory can also contain the directories of its child regions
 * (`europe/germany` next to `europe/germany/bremen`), so installing, replacing
 * and deleting only ever touch the known [PackageFileKind.installedName] entries,
 * never the directory as a whole.
 */
internal class RegionFiles(private val directories: AppDirectories) {
    private val fileSystem get() = directories.fileSystem
    private val recoveryMutex = Mutex()
    private var recovered = false

    fun regionDirectory(id: RegionId): Path = directories.regions / id.value

    /** Partial and complete downloads of [id]'s package [version]; other versions' leftovers are removed. */
    fun downloadDirectory(id: RegionId, version: String): Path {
        val regionDownloads = directories.downloads / key(id)
        if (fileSystem.exists(regionDownloads)) {
            fileSystem.list(regionDownloads).filter { it.name != version }.forEach(fileSystem::deleteRecursively)
        }
        return (regionDownloads / version).also(fileSystem::createDirectories)
    }

    fun deleteDownloads(id: RegionId) {
        fileSystem.deleteRecursively(directories.downloads / key(id))
    }

    /** An empty directory to build the new files in, on the same volume as the final location so moves are atomic. */
    fun newStagingDirectory(id: RegionId): Path {
        fileSystem.deleteRecursively(stagingDirectory(id))
        return newFilesIn(id).also(fileSystem::createDirectories)
    }

    /**
     * Moves the files built in [newStagingDirectory] into the region's directory. Existing files
     * are moved aside first and restored if anything fails, so the region is never left half-updated.
     */
    fun commit(id: RegionId) {
        val target = regionDirectory(id)
        val previous = previousFilesIn(id)
        fileSystem.createDirectories(target)
        fileSystem.createDirectories(previous)
        val replaced = mutableListOf<PackageFileKind>()
        try {
            for (kind in PackageFileKind.entries) {
                val name = kind.installedName
                if (fileSystem.exists(target / name)) {
                    fileSystem.atomicMove(target / name, previous / name)
                    replaced += kind
                }
                if (fileSystem.exists(newFilesIn(id) / name)) {
                    fileSystem.atomicMove(newFilesIn(id) / name, target / name)
                }
            }
            fileSystem.write(committedMarker(id)) { }
        } catch (e: IOException) {
            restorePrevious(id, replaced)
            throw e
        }
        fileSystem.deleteRecursively(stagingDirectory(id))
    }

    /** Removes the files of [id] but leaves child regions alone. */
    fun remove(id: RegionId) {
        val directory = regionDirectory(id)
        PackageFileKind.entries.forEach { fileSystem.deleteRecursively(directory / it.installedName) }
        deleteEmptyDirectories(directory)
    }

    /** Total size of the [kinds] files of [id] on disk. */
    fun sizeOnDisk(id: RegionId, kinds: Set<PackageFileKind>): Long = kinds.sumOf { kind ->
        val path = regionDirectory(id) / kind.installedName
        when {
            !fileSystem.exists(path) -> 0L
            fileSystem.metadata(path).isDirectory -> fileSystem.listRecursively(path).sumOf { fileSystem.metadata(it).size ?: 0L }
            else -> fileSystem.metadata(path).size ?: 0L
        }
    }

    /**
     * Cleans up after an install that was interrupted (app killed, battery dead) the first time it is
     * called in this process: a commit that did not finish is rolled back, leftovers are deleted. Must run
     * before the first install and before anyone reads the installed regions.
     */
    suspend fun ensureRecovered() {
        recoveryMutex.withLock {
            if (recovered) return
            recoverInterruptedInstalls()
            recovered = true
        }
    }

    private fun recoverInterruptedInstalls() {
        if (!fileSystem.exists(stagingRoot)) return
        for (leftover in fileSystem.list(stagingRoot)) {
            val id = runCatching { RegionId(leftover.name.replace(KEY_SEPARATOR, '/')) }.getOrNull()
            if (id != null && !fileSystem.exists(committedMarker(id))) {
                val interrupted = PackageFileKind.entries.filter { fileSystem.exists(previousFilesIn(id) / it.installedName) }
                restorePrevious(id, interrupted)
            }
            fileSystem.deleteRecursively(leftover)
        }
    }

    private fun restorePrevious(id: RegionId, kinds: List<PackageFileKind>) {
        for (kind in kinds) {
            val name = kind.installedName
            fileSystem.deleteRecursively(regionDirectory(id) / name)
            fileSystem.atomicMove(previousFilesIn(id) / name, regionDirectory(id) / name)
        }
    }

    private fun deleteEmptyDirectories(from: Path) {
        var directory: Path? = from
        while (directory != null && directory != directories.regions && fileSystem.exists(directory) &&
            fileSystem.list(directory).isEmpty()
        ) {
            fileSystem.delete(directory)
            directory = directory.parent
        }
    }

    private val stagingRoot: Path get() = directories.regions / STAGING_DIRECTORY

    // Region id segments only contain [a-z0-9-], so neither '.staging' nor '~' can clash with a region.
    private fun stagingDirectory(id: RegionId): Path = stagingRoot / key(id)

    private fun newFilesIn(id: RegionId): Path = stagingDirectory(id) / "new"

    private fun previousFilesIn(id: RegionId): Path = stagingDirectory(id) / "previous"

    private fun committedMarker(id: RegionId): Path = stagingDirectory(id) / "committed"

    private fun key(id: RegionId): String = id.value.replace('/', KEY_SEPARATOR)

    private companion object {
        const val STAGING_DIRECTORY = ".staging"
        const val KEY_SEPARATOR = '~'
    }
}

/** The name a package file has while it is a download, before it is installed. */
internal val PackageFileKind.downloadName: String
    get() = if (this == PackageFileKind.Routing) "$installedName.zip" else installedName
