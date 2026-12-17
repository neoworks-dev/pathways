package dev.neoworks.pathways.core.data.di

import dev.neoworks.pathways.core.common.AppDirectories
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.data.RegionCatalogRepository
import dev.neoworks.pathways.core.data.catalog.CatalogCache
import dev.neoworks.pathways.core.data.catalog.CatalogParser
import dev.neoworks.pathways.core.data.catalog.DefaultRegionCatalogRepository
import dev.neoworks.pathways.core.data.createHttpClient
import dev.neoworks.pathways.core.data.download.DownloadStateStore
import dev.neoworks.pathways.core.data.download.FileFetcher
import dev.neoworks.pathways.core.data.download.RegionDownloadRunner
import dev.neoworks.pathways.core.data.download.RegionFiles
import dev.neoworks.pathways.core.data.download.RegionInstaller
import dev.neoworks.pathways.core.data.download.systemStorageSpace
import dev.neoworks.pathways.core.data.installed.DefaultInstalledRegionRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Binds [RegionCatalogRepository], [InstalledRegionRepository] and
 * [dev.neoworks.pathways.core.data.RegionDownloader] (a different implementation per platform).
 * Needs `AppConfig`, `AppDirectories`, `AppDispatchers` and `InstalledRegionStore` from elsewhere.
 */
val dataModule: Module =
    module {
        includes(platformDownloaderModule)

        single { createHttpClient() }
        single { RegionFiles(get()) }
        single { DownloadStateStore() }

        single<RegionCatalogRepository> {
            DefaultRegionCatalogRepository(
                http = get(),
                config = get(),
                cache = CatalogCache(get()),
                parser = CatalogParser(),
                dispatchers = get(),
            )
        }
        single<InstalledRegionRepository> { DefaultInstalledRegionRepository(store = get(), files = get(), dispatchers = get()) }

        single { FileFetcher(http = get(), fileSystem = get<AppDirectories>().fileSystem) }
        single {
            RegionInstaller(
                fetcher = get(),
                files = get(),
                store = get(),
                storageSpace = systemStorageSpace(),
                directories = get(),
                dispatchers = get(),
            )
        }
        single { RegionDownloadRunner(installer = get(), states = get()) }
    }

/** The [dev.neoworks.pathways.core.data.RegionDownloader] binding: WorkManager on Android, a plain coroutine on iOS. */
internal expect val platformDownloaderModule: Module
