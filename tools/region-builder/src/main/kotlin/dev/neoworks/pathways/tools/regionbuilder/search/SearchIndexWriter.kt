package dev.neoworks.pathways.tools.regionbuilder.search

import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.tools.regionbuilder.deleteRecursivelyOrFail
import kotlinx.datetime.LocalDate
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/** Writes `search.sqlite` with the schema documented in docs/REGION_PACKAGES.md. */
internal object SearchIndexWriter {
    const val SCHEMA_VERSION = 1

    fun write(file: File, regionId: RegionId, osmDate: LocalDate, rows: List<SearchRow>) {
        file.deleteRecursivelyOrFail()
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { connection ->
            connection.autoCommit = false
            createSchema(connection)
            insertMeta(connection, regionId, osmDate)
            insertPlaces(connection, rows)
            rebuildFullTextIndex(connection)
            connection.commit()
            // Reclaim space and make the file self-contained (no -journal or -wal next to it).
            connection.autoCommit = true
            connection.createStatement().use { it.execute("VACUUM") }
        }
    }

    private fun createSchema(connection: Connection) {
        connection.createStatement().use { statement ->
            SCHEMA.forEach(statement::execute)
        }
    }

    private fun insertMeta(connection: Connection, regionId: RegionId, osmDate: LocalDate) {
        connection.prepareStatement("INSERT INTO meta(key, value) VALUES (?, ?)").use { statement ->
            mapOf(
                "schema_version" to SCHEMA_VERSION.toString(),
                "region_id" to regionId.value,
                "osm_date" to osmDate.toString(),
            ).forEach { (key, value) ->
                statement.setString(1, key)
                statement.setString(2, value)
                statement.addBatch()
            }
            statement.executeBatch()
        }
    }

    private fun insertPlaces(connection: Connection, rows: List<SearchRow>) {
        val sql = "INSERT INTO place(osm_id, name, category, lat, lon, address, rank) VALUES (?, ?, ?, ?, ?, ?, ?)"
        connection.prepareStatement(sql).use { statement ->
            rows.forEachIndexed { index, row ->
                statement.setString(1, row.osmId)
                statement.setString(2, row.name)
                statement.setString(3, row.category.name)
                statement.setDouble(4, row.point.latitude)
                statement.setDouble(5, row.point.longitude)
                statement.setString(6, row.address)
                statement.setInt(7, row.rank)
                statement.addBatch()
                if ((index + 1) % BATCH_SIZE == 0) statement.executeBatch()
            }
            statement.executeBatch()
        }
    }

    /** The FTS table has no content of its own (it reads `place`), so it only needs its index built. */
    private fun rebuildFullTextIndex(connection: Connection) {
        connection.createStatement().use { statement ->
            statement.execute("INSERT INTO place_fts(place_fts) VALUES ('rebuild')")
            statement.execute("INSERT INTO place_fts(place_fts) VALUES ('optimize')")
        }
    }

    private const val BATCH_SIZE = 10_000

    /** Verbatim from docs/REGION_PACKAGES.md; change both together and bump the schema version. */
    private val SCHEMA = listOf(
        "CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)",
        """
        CREATE TABLE place (
          id        INTEGER PRIMARY KEY,
          osm_id    TEXT NOT NULL,
          name      TEXT NOT NULL,
          category  TEXT NOT NULL,
          lat       REAL NOT NULL,
          lon       REAL NOT NULL,
          address   TEXT,
          rank      INTEGER NOT NULL
        )
        """.trimIndent(),
        "CREATE INDEX place_lat_lon ON place(lat, lon)",
        """
        CREATE VIRTUAL TABLE place_fts USING fts5(
          name, address,
          content='place', content_rowid='id',
          tokenize='unicode61 remove_diacritics 2', prefix='2 3 4'
        )
        """.trimIndent(),
    )
}
