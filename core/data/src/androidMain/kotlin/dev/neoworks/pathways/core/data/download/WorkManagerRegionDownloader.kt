package dev.neoworks.pathways.core.data.download

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Hands downloads to WorkManager (see [RegionDownloadWorker]), so they survive leaving the app
 * and a killed process. Work that is queued but whose worker has not started yet shows up as
 * [DownloadState.Queued], also in a fresh process that has no state of its own yet.
 */
internal class WorkManagerRegionDownloader(
    private val workManager: WorkManager,
    private val runner: RegionDownloadRunner,
    private val states: DownloadStateStore,
    private val scope: CoroutineScope,
) : RegionDownloader {
    override val downloads: Flow<Map<RegionId, DownloadState>> =
        combine(states.states, workManager.getWorkInfosByTagFlow(TAG)) { running, work ->
            val pending = work.filter { it.state in PENDING_STATES }.mapNotNull(::regionIdOf)
            pending.associateWith<RegionId, DownloadState> { DownloadState.Queued } + running
        }

    override fun download(region: CatalogRegion) {
        val current = states.states.value[region.id]
        // Show it at once; the worker may take a moment to start. A running download keeps its state.
        if (current == null || current is DownloadState.Failed) states.set(region.id, DownloadState.Queued)
        val request = OneTimeWorkRequestBuilder<RegionDownloadWorker>()
            .setInputData(
                workDataOf(
                    RegionDownloadWorker.KEY_REGION_ID to region.id.value,
                    RegionDownloadWorker.KEY_REGION_NAME to region.name,
                ),
            )
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(TAG)
            .addTag(regionTag(region.id))
            .build()
        // KEEP: tapping download twice must not start a second worker for the same region.
        workManager.enqueueUniqueWork(uniqueName(region.id), ExistingWorkPolicy.KEEP, request)
    }

    override fun cancel(id: RegionId) {
        states.clear(id)
        scope.launch {
            workManager.cancelUniqueWork(uniqueName(id)).await()
            runner.discard(id)
        }
    }

    private fun regionIdOf(info: WorkInfo): RegionId? = info.tags
        .firstOrNull { it.startsWith(REGION_TAG_PREFIX) }
        ?.removePrefix(REGION_TAG_PREFIX)
        ?.let { runCatching { RegionId(it) }.getOrNull() }

    private fun regionTag(id: RegionId) = "$REGION_TAG_PREFIX${id.value}"

    private fun uniqueName(id: RegionId) = "region-download:${id.value}"

    private companion object {
        const val TAG = "region-download"
        const val REGION_TAG_PREFIX = "region:"
        val PENDING_STATES = setOf(WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED, WorkInfo.State.RUNNING)
    }
}
