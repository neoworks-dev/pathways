package dev.neoworks.pathways.feature.regions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.action_back
import dev.neoworks.pathways.feature.regions.resources.action_refresh
import dev.neoworks.pathways.feature.regions.resources.regions_title
import dev.neoworks.pathways.feature.regions.ui.BrowseTab
import dev.neoworks.pathways.feature.regions.ui.DeleteDialog
import dev.neoworks.pathways.feature.regions.ui.DownloadedTab
import dev.neoworks.pathways.feature.regions.ui.RegionIcons
import dev.neoworks.pathways.feature.regions.ui.TabSwitcher
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonSize
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.LoadingSpinner
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The region browser. Stateless: everything it shows comes from [state], everything the user does goes to [actions]. */
@Composable
internal fun RegionsContent(state: RegionsUiState, actions: RegionsActions, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Header(isRefreshing = state.isRefreshing, onBack = onBack, onRefresh = actions::refresh)
        TabSwitcher(state.tab, onSelect = actions::selectTab, modifier = Modifier.padding(horizontal = 16.dp))
        when (state.tab) {
            RegionsTab.Browse -> BrowseTab(state, actions)
            RegionsTab.Downloaded -> DownloadedTab(state.downloaded, actions)
        }
    }
    state.pendingDeletion?.let { request ->
        DeleteDialog(request, onConfirm = actions::confirmDeletion, onDismiss = actions::dismissDeletion)
    }
}

@Composable
private fun Header(isRefreshing: Boolean, onBack: () -> Unit, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(RegionIcons.ArrowLeft, stringResource(Res.string.action_back), onClick = onBack)
        Text(stringResource(Res.string.regions_title), modifier = Modifier.weight(1f), style = NeoTypography.Title)
        if (isRefreshing) {
            LoadingSpinner(modifier = Modifier.padding(end = 12.dp), size = 20.dp)
        } else {
            Button(onClick = onRefresh, variant = ButtonVariant.Ghost, size = ButtonSize.Small) {
                Text(stringResource(Res.string.action_refresh))
            }
        }
    }
}
