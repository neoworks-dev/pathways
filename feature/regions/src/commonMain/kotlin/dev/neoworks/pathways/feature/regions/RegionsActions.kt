package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.model.RegionId

/** Everything the user can do on the regions screen; implemented by [RegionsViewModel]. */
internal interface RegionsActions {
    fun selectTab(tab: RegionsTab)

    fun changeQuery(query: String)

    /** Opens a folder of the catalog (and leaves the search). Null goes to the top level. */
    fun openFolder(id: RegionId?)

    /** Steps back out of the search or the open folder. */
    fun navigateUp()

    fun refresh()

    /** Starts a download, a retry after a failure, or an update to the catalog's newer version. */
    fun download(id: RegionId)

    /** Stops a download or dismisses a failed one. */
    fun cancelDownload(id: RegionId)

    fun requestDeletion(id: RegionId)

    fun confirmDeletion()

    fun dismissDeletion()
}
