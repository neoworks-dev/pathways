package dev.neoworks.pathways.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import org.koin.core.scope.Scope

// The Context is registered by `androidContext(...)` when Koin starts.
internal actual fun Scope.databaseBuilder(): RoomDatabase.Builder<PathwaysDatabase> =
    Room.databaseBuilder<PathwaysDatabase>(context = get<Context>().applicationContext, name = DATABASE_FILE_NAME)
