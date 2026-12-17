package dev.neoworks.pathways.di

import android.content.Context
import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import org.koin.core.module.Module
import org.koin.dsl.module

/** Android implementations of the platform services every module may use. */
fun androidPlatformModule(context: Context): Module = module {
    single<AppDirectories> { AndroidAppDirectories(context.applicationContext) }
    single<AppDispatchers> {
        object : AppDispatchers {
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
        }
    }
}

private class AndroidAppDirectories(context: Context) : AppDirectories {
    // Region data can be gigabytes: prefer external app storage, which is
    // usually larger, and fall back to internal storage.
    private val root: Path = (context.getExternalFilesDir(null) ?: context.filesDir).toOkioPath()

    override val regions: Path = root / "regions"
    override val downloads: Path = root / "downloads"
    override val fileSystem: FileSystem = FileSystem.SYSTEM
}
