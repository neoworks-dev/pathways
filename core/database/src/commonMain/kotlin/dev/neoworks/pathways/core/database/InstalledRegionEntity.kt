package dev.neoworks.pathways.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One row per installed region. Flat columns, so queries by position stay possible later. */
@Entity(tableName = "installed_region")
internal data class InstalledRegionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
    /** ISO date (`2026-12-01`) of the OSM data the package was built from. */
    val version: String,
    val sizeBytes: Long,
    val directory: String,
    /** [dev.neoworks.pathways.core.model.PackageFileKind] names, comma separated. */
    val kinds: String,
    val installedAtEpochMillis: Long,
)
