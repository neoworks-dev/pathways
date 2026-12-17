package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.regions.DownloadedState
import dev.neoworks.pathways.feature.regions.RegionsActions
import dev.neoworks.pathways.feature.regions.RegionsTab
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.downloaded_browse
import dev.neoworks.pathways.feature.regions.resources.downloaded_empty_message
import dev.neoworks.pathways.feature.regions.resources.downloaded_empty_title
import dev.neoworks.pathways.feature.regions.resources.downloaded_section_active
import dev.neoworks.pathways.feature.regions.resources.downloaded_section_installed
import dev.neoworks.pathways.feature.regions.resources.downloaded_storage_used
import dev.neoworks.pathways.feature.regions.resources.region_count
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Card
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.SectionHeader
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What is on the device: storage used, running downloads, and the installed regions to update or delete. */
@Composable
internal fun DownloadedTab(downloaded: DownloadedState, actions: RegionsActions, modifier: Modifier = Modifier) {
    if (downloaded.installed.isEmpty() && downloaded.inProgress.isEmpty()) {
        EmptyDownloads(onBrowse = { actions.selectTab(RegionsTab.Browse) }, modifier = modifier)
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { StorageSummary(downloaded) }
        if (downloaded.inProgress.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.downloaded_section_active), Modifier.padding(top = 8.dp)) }
            items(downloaded.inProgress, key = { "active:${it.id.value}" }) { row ->
                BrowseRowItem(row, onOpen = {}, onDownload = actions::download, onCancel = actions::cancelDownload)
            }
        }
        if (downloaded.installed.isNotEmpty()) {
            item { SectionHeader(stringResource(Res.string.downloaded_section_installed), Modifier.padding(top = 8.dp)) }
            items(downloaded.installed, key = { "installed:${it.id.value}" }) { row ->
                InstalledRowItem(row, onUpdate = actions::download, onCancel = actions::cancelDownload, onDelete = actions::requestDeletion)
            }
        }
    }
}

@Composable
private fun StorageSummary(downloaded: DownloadedState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.downloaded_storage_used), color = NeoTheme.colors.muted, style = NeoTypography.Caption)
        Text(formatSize(downloaded.totalBytes), style = NeoTypography.Heading)
        val count = downloaded.installed.size
        Text(pluralStringResource(Res.plurals.region_count, count, count), color = NeoTheme.colors.muted, style = NeoTypography.Caption)
    }
}

@Composable
private fun EmptyDownloads(onBrowse: () -> Unit, modifier: Modifier) {
    CenteredMessage(modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.downloaded_empty_title), style = NeoTypography.Title)
            Text(stringResource(Res.string.downloaded_empty_message), color = NeoTheme.colors.muted)
            Button(onClick = onBrowse, variant = ButtonVariant.Primary) { Text(stringResource(Res.string.downloaded_browse)) }
        }
    }
}
