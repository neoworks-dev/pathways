package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.regions.CatalogProblem
import dev.neoworks.pathways.feature.regions.CatalogStatus
import dev.neoworks.pathways.feature.regions.RegionsActions
import dev.neoworks.pathways.feature.regions.RegionsUiState
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.action_clear_search
import dev.neoworks.pathways.feature.regions.resources.action_retry
import dev.neoworks.pathways.feature.regions.resources.catalog_loading
import dev.neoworks.pathways.feature.regions.resources.catalog_stale_offline
import dev.neoworks.pathways.feature.regions.resources.catalog_stale_other
import dev.neoworks.pathways.feature.regions.resources.catalog_unavailable_title
import dev.neoworks.pathways.feature.regions.resources.search_empty
import dev.neoworks.pathways.feature.regions.resources.search_placeholder
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.LoadingSpinner
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The catalog: a search field over the whole catalog, then either its results or the open folder. */
@Composable
internal fun BrowseTab(state: RegionsUiState, actions: RegionsActions, modifier: Modifier = Modifier) {
    when (val catalog = state.catalog) {
        CatalogStatus.Loading -> CenteredMessage(modifier) {
            LoadingSpinner(size = 32.dp, label = stringResource(Res.string.catalog_loading))
        }
        is CatalogStatus.Unavailable -> CatalogUnavailable(catalog.problem, onRetry = actions::refresh, modifier = modifier)
        CatalogStatus.Ready -> Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SearchField(
                query = state.query,
                onQueryChange = actions::changeQuery,
                placeholder = stringResource(Res.string.search_placeholder),
                clearDescription = stringResource(Res.string.action_clear_search),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            state.staleCatalogProblem?.let { StaleCatalogNotice(it, Modifier.padding(horizontal = 16.dp)) }
            if (!state.isSearching) {
                Breadcrumbs(state.breadcrumb, onOpen = actions::openFolder, modifier = Modifier.padding(horizontal = 16.dp))
            }
            BrowseList(state, actions)
        }
    }
}

@Composable
private fun BrowseList(state: RegionsUiState, actions: RegionsActions) {
    if (state.browseRows.isEmpty() && state.isSearching) {
        CenteredMessage(Modifier.fillMaxSize()) {
            Text(stringResource(Res.string.search_empty, state.query.trim()), color = NeoTheme.colors.muted)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.browseRows, key = { it.id.value }) { row ->
            BrowseRowItem(row, onOpen = actions::openFolder, onDownload = actions::download, onCancel = actions::cancelDownload)
        }
    }
}

@Composable
private fun CatalogUnavailable(problem: CatalogProblem, onRetry: () -> Unit, modifier: Modifier) {
    CenteredMessage(modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.catalog_unavailable_title), style = NeoTypography.Title)
            Text(catalogProblemMessage(problem), color = NeoTheme.colors.muted)
            Button(onClick = onRetry, variant = ButtonVariant.Primary) { Text(stringResource(Res.string.action_retry)) }
        }
    }
}

/** Shown above an old list when refreshing it failed, so offline use is not mistaken for a current list. */
@Composable
private fun StaleCatalogNotice(problem: CatalogProblem, modifier: Modifier = Modifier) {
    val colors = NeoTheme.colors
    val message = if (problem == CatalogProblem.Offline) Res.string.catalog_stale_offline else Res.string.catalog_stale_other
    Text(
        text = stringResource(message),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.warningSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        color = colors.warning,
        style = NeoTypography.Caption,
    )
}

@Composable
internal fun CenteredMessage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}
