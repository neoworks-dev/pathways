package dev.neoworks.pathways.feature.regions

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** Connects [RegionsContent] to its [RegionsViewModel]. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun RegionsScreen(onBack: () -> Unit, viewModel: RegionsViewModel = koinViewModel()) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    // Back first leaves the search or the open folder; only at the top does it leave the screen.
    // TODO: move to NavigationEventHandler once the app uses navigationevent; BackHandler still works on both platforms.
    @Suppress("DEPRECATION")
    BackHandler(enabled = state.canNavigateUp, onBack = viewModel::navigateUp)
    RegionsContent(state = state, actions = viewModel, onBack = onBack)
}
