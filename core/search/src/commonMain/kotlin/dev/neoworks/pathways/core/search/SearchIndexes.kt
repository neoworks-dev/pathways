package dev.neoworks.pathways.core.search

import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READONLY
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The open search databases of the installed regions. They are opened read-only the first time
 * a search needs them, and closed once their region is deleted or replaced by a new version.
 * Queries run one at a time, because a SQLite connection is not thread-safe.
 */
internal class SearchIndexes(private val installedRegions: InstalledRegionRepository) {
    private class Open(val path: String, val index: RegionIndex)

    private val driver = BundledSQLiteDriver()
    private val mutex = Mutex()
    private val open = mutableMapOf<RegionId, Open>()

    /** Runs [block] with an index per installed region that has a usable search file. Blocks the thread: call on the I/O dispatcher. */
    suspend fun <T> use(block: (List<RegionIndex>) -> T): T {
        val installed = installedRegions.installed.first()
        return mutex.withLock {
            sync(installed)
            block(open.values.map { it.index })
        }
    }

    private fun sync(installed: List<InstalledRegion>) {
        val wanted = installed.filter { PackageFileKind.Search in it.kinds }.associateBy { it.id }
        val stale = open.filter { (id, current) -> wanted[id]?.let(::searchFile) != current.path }
        stale.forEach { (id, current) ->
            current.index.close()
            open.remove(id)
        }
        for ((id, region) in wanted) {
            if (id in open) continue
            val path = searchFile(region)
            val index = openIndex(id, path) ?: continue
            open[id] = Open(path, index)
        }
    }

    private fun openIndex(id: RegionId, path: String): RegionIndex? = try {
        RegionIndex(id, driver.open(path, SQLITE_OPEN_READONLY))
    } catch (_: SQLiteException) {
        // Missing or damaged file: search the other regions; the next call tries again.
        null
    }

    private fun searchFile(region: InstalledRegion): String = "${region.directory.trimEnd('/')}/${PackageFileKind.Search.installedName}"
}
