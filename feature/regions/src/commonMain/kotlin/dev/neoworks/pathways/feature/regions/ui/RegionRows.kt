package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.feature.regions.BrowseRow
import dev.neoworks.pathways.feature.regions.InstalledRow
import dev.neoworks.pathways.feature.regions.RegionStatus
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.action_delete
import dev.neoworks.pathways.feature.regions.resources.downloaded_version
import dev.neoworks.pathways.feature.regions.resources.progress_of
import dev.neoworks.pathways.feature.regions.resources.region_count
import dev.neoworks.pathways.feature.regions.resources.status_update_available
import dev.neoworks.ui.ButtonSize
import dev.neoworks.ui.Card
import dev.neoworks.ui.CardPadding
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.ListRow
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A region of the catalog: opens its sub-regions when it has any, and offers its own download. */
@Composable
internal fun BrowseRowItem(
    row: BrowseRow,
    onOpen: (RegionId) -> Unit,
    onDownload: (RegionId) -> Unit,
    onCancel: (RegionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val opensFolder = row.childCount > 0
    Card(modifier = modifier, padding = CardPadding.None) {
        ListRow(
            title = row.name,
            subtitle = browseSubtitle(row),
            onClick = if (opensFolder) ({ onOpen(row.id) }) else null,
            chevron = opensFolder,
            trailing = { StatusAction(row.status, onDownload = { onDownload(row.id) }, onCancel = { onCancel(row.id) }) },
        )
        RowProgress(row.status)
    }
}

/** A region on the device, with the actions that belong to it. */
@Composable
internal fun InstalledRowItem(
    row: InstalledRow,
    onUpdate: (RegionId) -> Unit,
    onCancel: (RegionId) -> Unit,
    onDelete: (RegionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier, padding = CardPadding.None) {
        ListRow(
            title = row.name,
            subtitle = installedSubtitle(row),
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusAction(row.status, onDownload = { onUpdate(row.id) }, onCancel = { onCancel(row.id) }, showInstalledBadge = false)
                    if (!row.status.isActive) {
                        IconButton(RegionIcons.Trash, stringResource(Res.string.action_delete, row.name), onClick = {
                            onDelete(row.id)
                        }, size = ButtonSize.Small)
                    }
                }
            },
        )
        RowProgress(row.status)
    }
}

/** The bar under a downloading row, or the reason under a failed one. */
@Composable
private fun RowProgress(status: RegionStatus) {
    when (status) {
        is RegionStatus.Downloading -> ProgressBar(status.fraction, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        is RegionStatus.Failed -> Text(
            text = failureMessage(status.reason),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            color = NeoTheme.colors.danger,
            style = NeoTypography.Caption,
        )
        else -> Unit
    }
}

@Composable
private fun browseSubtitle(row: BrowseRow): String? {
    val details = buildList {
        row.path?.let(::add)
        val status = row.status
        if (status is RegionStatus.Downloading) {
            add(stringResource(Res.string.progress_of, formatSize(status.downloadedBytes), formatSize(status.totalBytes)))
        } else {
            if (row.childCount > 0) add(pluralStringResource(Res.plurals.region_count, row.childCount, row.childCount))
            row.sizeBytes?.let { add(formatSize(it)) }
        }
    }
    return joinDetails(details)
}

@Composable
private fun installedSubtitle(row: InstalledRow): String? {
    val status = row.status
    val details = buildList {
        if (status is RegionStatus.Downloading) {
            add(stringResource(Res.string.progress_of, formatSize(status.downloadedBytes), formatSize(status.totalBytes)))
        } else {
            add(formatSize(row.sizeBytes))
            add(stringResource(Res.string.downloaded_version, row.version.toString()))
            if (status is RegionStatus.UpdateAvailable) add(stringResource(Res.string.status_update_available))
        }
    }
    return joinDetails(details)
}
