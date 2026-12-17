package dev.neoworks.pathways.core.database

import androidx.room.RoomDatabase
import org.koin.core.scope.Scope

/** The platform's way to locate the database file; everything else is shared. */
internal expect fun Scope.databaseBuilder(): RoomDatabase.Builder<PathwaysDatabase>
