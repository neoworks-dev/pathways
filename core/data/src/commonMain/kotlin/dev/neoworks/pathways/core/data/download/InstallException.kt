package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.model.DownloadFailure

/** Stops an install with the reason to show; only thrown and caught inside the download package. */
internal class InstallException(val reason: DownloadFailure, cause: Throwable? = null) :
    Exception("Region install failed: $reason", cause)
