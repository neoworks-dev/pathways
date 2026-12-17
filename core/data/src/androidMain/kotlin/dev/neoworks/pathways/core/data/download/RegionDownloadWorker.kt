package dev.neoworks.pathways.core.data.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.neoworks.pathways.core.data.RegionCatalogRepository
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Downloads one region as a foreground service (type `dataSync`), so the download keeps
 * going when the user leaves the app. Progress goes to the shared [DownloadStateStore]
 * (which the UI reads) and to the notification.
 */
internal class RegionDownloadWorker(
    context: Context,
    parameters: WorkerParameters,
    private val catalog: RegionCatalogRepository,
    private val runner: RegionDownloadRunner,
    private val states: DownloadStateStore,
    private val notifications: DownloadNotifications,
) : CoroutineWorker(context, parameters) {
    private val regionId: RegionId? = inputData.getString(KEY_REGION_ID)?.let { value -> runCatching { RegionId(value) }.getOrNull() }
    private val regionName: String = inputData.getString(KEY_REGION_NAME).orEmpty()

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(state = null)

    override suspend fun doWork(): Result {
        val id = regionId ?: return Result.failure()
        val region = catalog.catalog.first()?.regions?.firstOrNull { it.id == id }
        if (region == null) {
            notifications.showOutcome(id, regionName, failure = DownloadFailure.Unknown)
            return Result.failure()
        }
        showForeground(null)
        return coroutineScope {
            val notificationUpdates = launch { keepNotificationUpdated(id) }
            try {
                when (val result = runner.run(region)) {
                    InstallResult.Installed -> {
                        notifications.showOutcome(id, region.name, failure = null)
                        Result.success()
                    }
                    is InstallResult.Failed -> {
                        notifications.showOutcome(id, region.name, result.reason)
                        Result.failure()
                    }
                }
            } finally {
                notificationUpdates.cancel()
            }
        }
    }

    private suspend fun keepNotificationUpdated(id: RegionId) {
        states.states.map { it[id] }.distinctUntilChanged().conflate().collect { state ->
            showForeground(state)
            // Android drops notification updates that come in faster than this anyway.
            delay(NOTIFICATION_INTERVAL_MILLIS)
        }
    }

    private suspend fun showForeground(state: DownloadState?) {
        try {
            setForeground(foregroundInfo(state))
        } catch (e: CancellationException) {
            throw e
        } catch (_: IllegalStateException) {
            // The system refused a foreground service (e.g. started from the background without
            // quota). The download still runs, only less protected from being killed.
        }
    }

    private fun foregroundInfo(state: DownloadState?): ForegroundInfo {
        val id = regionId ?: RegionId(FALLBACK_ID)
        val cancel = WorkManager.getInstance(applicationContext).createCancelPendingIntent(getId())
        return notifications.foregroundInfo(id, regionName, state, cancel)
    }

    companion object {
        const val KEY_REGION_ID = "region_id"
        const val KEY_REGION_NAME = "region_name"
        private const val FALLBACK_ID = "unknown"
        private const val NOTIFICATION_INTERVAL_MILLIS = 500L
    }
}
