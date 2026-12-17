package dev.neoworks.pathways.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.pathways.feature.search.resources.Res
import dev.neoworks.pathways.feature.search.resources.search_idle_body
import dev.neoworks.pathways.feature.search.resources.search_idle_title
import dev.neoworks.pathways.feature.search.resources.search_no_regions_body
import dev.neoworks.pathways.feature.search.resources.search_no_regions_title
import dev.neoworks.pathways.feature.search.resources.search_no_results_body
import dev.neoworks.pathways.feature.search.resources.search_no_results_title
import dev.neoworks.pathways.feature.search.resources.search_searching
import dev.neoworks.ui.LoadingSpinner
import dev.neoworks.ui.LocalTextStyle
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SearchScreen(onBack: () -> Unit, onPlaceSelected: (Place) -> Unit, viewModel: SearchViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchContent(state, viewModel::onQueryChange, onBack, onPlaceSelected)
}

/** Stateless search screen: query field on top, results or a hint below. */
@Composable
internal fun SearchContent(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onPlaceSelected: (Place) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(NeoTheme.colors.canvas)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SearchField(initialQuery = state.query, onQueryChange = onQueryChange, onBack = onBack)
        Box(Modifier.weight(1f).fillMaxWidth().imePadding()) {
            when (state.status) {
                SearchStatus.Results -> Results(state.results, onPlaceSelected)
                SearchStatus.Searching ->
                    if (state.results.isEmpty()) Searching() else Results(state.results, onPlaceSelected)
                SearchStatus.Idle -> Message(Res.string.search_idle_title, stringResource(Res.string.search_idle_body))
                SearchStatus.NoRegions -> Message(Res.string.search_no_regions_title, stringResource(Res.string.search_no_regions_body))
                SearchStatus.NoResults ->
                    Message(Res.string.search_no_results_title, stringResource(Res.string.search_no_results_body, state.query.trim()))
            }
        }
    }
}

@Composable
private fun Results(results: List<SearchResult>, onPlaceSelected: (Place) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(results, key = { it.place.osmId }) { result ->
            SearchResultRow(result, onClick = { onPlaceSelected(result.place) })
        }
    }
}

@Composable
private fun BoxScope.Searching() {
    LoadingSpinner(Modifier.align(Alignment.TopCenter).padding(top = 32.dp), label = stringResource(Res.string.search_searching))
}

@Composable
private fun BoxScope.Message(title: StringResource, body: String) {
    Column(
        Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(title), style = NeoTypography.Title.copy(textAlign = TextAlign.Center))
        Text(body, color = NeoTheme.colors.muted, style = LocalTextStyle.current.copy(textAlign = TextAlign.Center))
    }
}
