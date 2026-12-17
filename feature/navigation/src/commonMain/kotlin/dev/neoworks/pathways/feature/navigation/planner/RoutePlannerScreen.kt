package dev.neoworks.pathways.feature.navigation.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.neoworks.pathways.core.map.MapMarker
import dev.neoworks.pathways.core.map.PathwaysMap
import dev.neoworks.pathways.core.map.rememberPathwaysMapState
import dev.neoworks.pathways.core.model.GeoPoint
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.feature.navigation.geo.boundingBox
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.planner_back
import dev.neoworks.pathways.feature.navigation.resources.planner_from_location
import dev.neoworks.pathways.feature.navigation.resources.planner_title
import dev.neoworks.pathways.feature.navigation.resources.planner_title_unnamed
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoRadius
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun RoutePlannerScreen(
    destination: GeoPoint,
    destinationName: String?,
    onBack: () -> Unit,
    onStartGuidance: () -> Unit,
    onOpenRegions: (() -> Unit)?,
    viewModel: RoutePlannerViewModel = koinViewModel(parameters = { parametersOf(destination, destinationName) }),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RoutePlannerContent(
        state = state,
        actions = PlannerActions(
            onBack = onBack,
            onModeSelected = viewModel::onModeSelected,
            onToggleSteps = viewModel::toggleSteps,
            onRetry = viewModel::retry,
            onStart = { if (viewModel.startGuidance()) onStartGuidance() },
            onOpenRegions = onOpenRegions,
        ),
    )
}

/** What the planner screen can do; [onOpenRegions] is null where the app cannot open the region browser from here. */
internal class PlannerActions(
    val onBack: () -> Unit,
    val onModeSelected: (TravelMode) -> Unit,
    val onToggleSteps: () -> Unit,
    val onRetry: () -> Unit,
    val onStart: () -> Unit,
    val onOpenRegions: (() -> Unit)?,
)

/** Stateless planner: the map with the route on top, the plan (mode, summary, steps or an error) below. */
@Composable
internal fun RoutePlannerContent(state: RoutePlannerUiState, actions: PlannerActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(NeoTheme.colors.canvas)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            RouteMap(state)
            IconButton(
                icon = NavigationIcons.Back,
                description = stringResource(Res.string.planner_back),
                onClick = actions.onBack,
                modifier = Modifier.align(
                    Alignment.TopStart,
                ).safeDrawingPadding().padding(8.dp).background(NeoTheme.colors.surface, RoundedCornerShape(percent = 50)),
                variant = ButtonVariant.Ghost,
            )
        }
        PlanPanel(state, actions)
    }
}

@Composable
private fun RouteMap(state: RoutePlannerUiState) {
    val mapState = rememberPathwaysMapState()
    val route = state.route
    // Fit the whole route into the part of the screen above the panel whenever a new route arrives.
    LaunchedEffect(route) {
        route?.points?.boundingBox()?.let { mapState.animateTo(it) }
    }
    PathwaysMap(
        state = mapState,
        modifier = Modifier.fillMaxSize(),
        route = route,
        markers = listOf(MapMarker(DESTINATION_MARKER_ID, state.destination, state.destinationName)),
    )
}

@Composable
private fun PlanPanel(state: RoutePlannerUiState, actions: PlannerActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = NeoRadius.Media, topEnd = NeoRadius.Media))
            .background(NeoTheme.colors.surface)
            .navigationBarsPadding()
            .padding(16.dp),
    ) {
        Text(
            text =
            state.destinationName?.let { stringResource(Res.string.planner_title, it) }
                ?: stringResource(Res.string.planner_title_unnamed),
            style = NeoTypography.Title,
            maxLines = 2,
        )
        Text(stringResource(Res.string.planner_from_location), color = NeoTheme.colors.muted, style = NeoTypography.Caption)
        TravelModeSelect(state.mode, actions.onModeSelected, Modifier.padding(top = 12.dp))
        PlanStatus(state, actions, Modifier.padding(top = 16.dp))
    }
}

private const val DESTINATION_MARKER_ID = "destination"
