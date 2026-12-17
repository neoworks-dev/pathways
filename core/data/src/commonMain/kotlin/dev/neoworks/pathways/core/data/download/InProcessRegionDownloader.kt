package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.data.RegionDownloader
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Runs downloads as coroutines in an app-wide [scope].
 *
 * This is what iOS uses. Limitation: iOS suspends an app shortly after it goes
 * to the background, so a download pauses until the app is opened again; the
 * partial file is kept and the user resumes it by tapping download again
 * (background `URLSession` transfers would remove this limitation).
 */
internal class InProcessRegionDownloader(
    private val runner: RegionDownloadRunner,
    private val states: DownloadStateStore,
    private val scope: CoroutineScope,
) : RegionDownloader {
    private val jobs = MutableStateFlow<Map<RegionId, Job>>(emptyMap())

    override val downloads: Flow<Map<RegionId, DownloadState>> = states.states

    override fun download(region: CatalogRegion) {
        val job = scope.launch(start = CoroutineStart.LAZY) { runner.run(region) }
        var registered = false
        // Atomic check-and-add, so two quick taps start one download.
        jobs.update { current ->
            registered = current[region.id]?.isActive != true
            if (registered) current + (region.id to job) else current
        }
        if (registered) {
            job.invokeOnCompletion { jobs.update { current -> if (current[region.id] === job) current - region.id else current } }
            job.start()
        } else {
            job.cancel()
        }
    }

    override fun cancel(id: RegionId) {
        val running = jobs.value[id]
        scope.launch {
            running?.cancelAndJoin()
            runner.discard(id)
        }
    }
}
