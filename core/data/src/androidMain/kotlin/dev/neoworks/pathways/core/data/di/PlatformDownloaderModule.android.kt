package dev.neoworks.pathways.core.data.di

import androidx.work.WorkManager
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.data.download.DownloadNotifications
import dev.neoworks.pathways.core.data.download.RegionDownloadWorker
import dev.neoworks.pathways.core.data.download.WorkManagerRegionDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformDownloaderModule: Module =
    module {
        single { DownloadNotifications(androidContext()) }
        workerOf(::RegionDownloadWorker)
        single<RegionDownloader> {
            WorkManagerRegionDownloader(
                workManager = WorkManager.getInstance(androidContext()),
                runner = get(),
                states = get(),
                scope = CoroutineScope(SupervisorJob() + get<AppDispatchers>().io),
            )
        }
    }
