package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.feature.regions.ByteUnit
import dev.neoworks.pathways.feature.regions.CatalogProblem
import dev.neoworks.pathways.feature.regions.byteSizeOf
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.catalog_app_too_old_message
import dev.neoworks.pathways.feature.regions.resources.catalog_invalid_message
import dev.neoworks.pathways.feature.regions.resources.catalog_offline_message
import dev.neoworks.pathways.feature.regions.resources.details_separator
import dev.neoworks.pathways.feature.regions.resources.failure_corrupted
import dev.neoworks.pathways.feature.regions.resources.failure_network
import dev.neoworks.pathways.feature.regions.resources.failure_storage
import dev.neoworks.pathways.feature.regions.resources.failure_unknown
import dev.neoworks.pathways.feature.regions.resources.size_bytes
import dev.neoworks.pathways.feature.regions.resources.size_gigabytes
import dev.neoworks.pathways.feature.regions.resources.size_kilobytes
import dev.neoworks.pathways.feature.regions.resources.size_megabytes
import org.jetbrains.compose.resources.stringResource

/** A size like `41.2 MB`. */
@Composable
internal fun formatSize(bytes: Long): String {
    val size = byteSizeOf(bytes)
    val template = when (size.unit) {
        ByteUnit.Bytes -> Res.string.size_bytes
        ByteUnit.Kilobytes -> Res.string.size_kilobytes
        ByteUnit.Megabytes -> Res.string.size_megabytes
        ByteUnit.Gigabytes -> Res.string.size_gigabytes
    }
    return stringResource(template, size.value)
}

/** Joins the parts of a subtitle (`Europe › Germany · 41.2 MB`); null when there are none. */
@Composable
internal fun joinDetails(parts: List<String>): String? = parts.reduceOrNull { joined, next ->
    stringResource(Res.string.details_separator, joined, next)
}

@Composable
internal fun failureMessage(reason: DownloadFailure): String = stringResource(
    when (reason) {
        DownloadFailure.Network -> Res.string.failure_network
        DownloadFailure.NotEnoughStorage -> Res.string.failure_storage
        DownloadFailure.Corrupted -> Res.string.failure_corrupted
        DownloadFailure.Cancelled, DownloadFailure.Unknown -> Res.string.failure_unknown
    },
)

@Composable
internal fun catalogProblemMessage(problem: CatalogProblem): String = stringResource(
    when (problem) {
        CatalogProblem.Offline -> Res.string.catalog_offline_message
        CatalogProblem.AppTooOld -> Res.string.catalog_app_too_old_message
        CatalogProblem.Invalid -> Res.string.catalog_invalid_message
    },
)
