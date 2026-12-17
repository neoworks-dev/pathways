package dev.neoworks.pathways.core.data.di

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.data.download.InProcessRegionDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDownloaderModule: Module =
    module {
        single<RegionDownloader> {
            // Lives as long as the process, like the singleton that owns it.
            val appScope = CoroutineScope(SupervisorJob() + get<AppDispatchers>().io)
            InProcessRegionDownloader(runner = get(), states = get(), scope = appScope)
        }
    }
