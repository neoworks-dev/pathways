package dev.neoworks.pathways.core.search

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import okio.FileSystem
import okio.Path
import kotlin.random.Random

/** A row of the documented `place` table. */
internal data class PlaceRow(
    val osmId: String,
    val name: String,
    val category: String,
    val lat: Double,
    val lon: Double,
    val address: String? = null,
    val rank: Int = 10,
)

internal object UnconfinedDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
}

internal class FakeInstalledRegions : InstalledRegionRepository {
    val state = MutableStateFlow<List<InstalledRegion>>(emptyList())
    override val installed = state

    override suspend fun delete(id: RegionId) {
        state.value = state.value.filterNot { it.id == id }
    }
}

/** Builds region directories with a real `search.sqlite` in a temporary directory. */
internal class SearchIndexFixture {
    private val root: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "pathways-search-test-${Random.nextLong().toULong()}"

    init {
        FileSystem.SYSTEM.createDirectories(root)
    }

    /** Creates the region's index with [rows] and returns it as an installed region. */
    fun region(
        id: String,
        rows: List<PlaceRow>,
        kinds: Set<PackageFileKind> = setOf(PackageFileKind.Map, PackageFileKind.Search),
    ): InstalledRegion {
        val directory = root / id
        FileSystem.SYSTEM.createDirectories(directory)
        if (PackageFileKind.Search in kinds) writeIndex((directory / PackageFileKind.Search.installedName).toString(), rows)
        return InstalledRegion(
            id = RegionId(id),
            name = id,
            bounds = BoundingBox(-180.0, -90.0, 180.0, 90.0),
            version = LocalDate(2026, 12, 1),
            sizeBytes = 1,
            directory = directory.toString(),
            kinds = kinds,
        )
    }

    fun delete() = FileSystem.SYSTEM.deleteRecursively(root)

    // The schema of docs/REGION_PACKAGES.md.
    private fun writeIndex(path: String, rows: List<PlaceRow>) {
        BundledSQLiteDriver().open(path).use { db ->
            db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
            db.execSQL(
                """
                CREATE TABLE place (
                  id INTEGER PRIMARY KEY, osm_id TEXT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL,
                  lat REAL NOT NULL, lon REAL NOT NULL, address TEXT, rank INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX place_lat_lon ON place(lat, lon)")
            db.execSQL(
                """
                CREATE VIRTUAL TABLE place_fts USING fts5(
                  name, address, content='place', content_rowid='id',
                  tokenize='unicode61 remove_diacritics 2', prefix='2 3 4'
                )
                """.trimIndent(),
            )
            db.prepare("INSERT INTO place (osm_id, name, category, lat, lon, address, rank) VALUES (?, ?, ?, ?, ?, ?, ?)").use { insert ->
                for (row in rows) {
                    insert.reset()
                    insert.bindText(1, row.osmId)
                    insert.bindText(2, row.name)
                    insert.bindText(3, row.category)
                    insert.bindDouble(4, row.lat)
                    insert.bindDouble(5, row.lon)
                    if (row.address == null) insert.bindNull(6) else insert.bindText(6, row.address)
                    insert.bindLong(7, row.rank.toLong())
                    insert.step()
                }
            }
            db.execSQL("INSERT INTO place_fts(place_fts) VALUES('rebuild')")
        }
    }
}
