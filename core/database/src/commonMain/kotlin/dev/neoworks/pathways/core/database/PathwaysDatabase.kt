package dev.neoworks.pathways.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(entities = [InstalledRegionEntity::class], version = 1)
@ConstructedBy(PathwaysDatabaseConstructor::class)
internal abstract class PathwaysDatabase : RoomDatabase() {
    abstract fun installedRegions(): InstalledRegionDao
}

// Room generates the actual for every target.
@Suppress("KotlinNoActualForExpect")
internal expect object PathwaysDatabaseConstructor : RoomDatabaseConstructor<PathwaysDatabase> {
    override fun initialize(): PathwaysDatabase
}

internal const val DATABASE_FILE_NAME = "pathways.db"
