package dev.neoworks.pathways.core.database

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.scope.Scope
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
internal actual fun Scope.databaseBuilder(): RoomDatabase.Builder<PathwaysDatabase> {
    val directory = NSFileManager.defaultManager.URLForDirectory(NSApplicationSupportDirectory, NSUserDomainMask, null, true, null) as NSURL
    return Room.databaseBuilder<PathwaysDatabase>(name = "${requireNotNull(directory.path)}/$DATABASE_FILE_NAME")
}
