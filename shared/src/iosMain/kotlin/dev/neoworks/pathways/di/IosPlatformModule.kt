package dev.neoworks.pathways.di

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.common.AppDispatchers
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

/** iOS implementations of the platform services every module may use. */
fun iosPlatformModule(): Module = module {
    single<AppDirectories> { IosAppDirectories() }
    single<AppDispatchers> {
        object : AppDispatchers {
            override val io: CoroutineDispatcher = Dispatchers.IO
            override val default: CoroutineDispatcher = Dispatchers.Default
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class IosAppDirectories : AppDirectories {
    override val regions: Path = directory(NSApplicationSupportDirectory) / "regions"
    override val downloads: Path = directory(NSCachesDirectory) / "downloads"
    override val fileSystem: FileSystem = FileSystem.SYSTEM

    private fun directory(kind: ULong): Path {
        val url = NSFileManager.defaultManager.URLForDirectory(kind, NSUserDomainMask, null, true, null) as NSURL
        return requireNotNull(url.path).toPath()
    }
}
