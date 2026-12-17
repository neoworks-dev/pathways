package dev.neoworks.pathways.feature.navigation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.Maneuver
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_data_hint
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_data_title
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_location_hint
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_location_title
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_path_hint
import dev.neoworks.pathways.feature.navigation.resources.planner_error_no_path_title
import dev.neoworks.pathways.feature.navigation.resources.planner_error_not_routable_hint
import dev.neoworks.pathways.feature.navigation.resources.planner_error_not_routable_title
import dev.neoworks.pathways.feature.navigation.resources.planner_error_other_title
import dev.neoworks.pathways.feature.navigation.resources.planner_hide_steps
import dev.neoworks.pathways.feature.navigation.resources.planner_locating
import dev.neoworks.pathways.feature.navigation.resources.planner_open_regions
import dev.neoworks.pathways.feature.navigation.resources.planner_retry
import dev.neoworks.pathways.feature.navigation.resources.planner_routing
import dev.neoworks.pathways.feature.navigation.resources.planner_show_steps
import dev.neoworks.pathways.feature.navigation.resources.planner_start
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.pathways.feature.navigation.ui.distanceLabel
import dev.neoworks.pathways.feature.navigation.ui.durationLabel
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonSize
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.LoadingSpinner
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.StatusBadge
import dev.neoworks.ui.StatusTone
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The part of the panel that depends on where planning stands: waiting, the route, or what went wrong. */
@Composable
internal fun PlanStatus(state: RoutePlannerUiState, actions: PlannerActions, modifier: Modifier = Modifier) {
    when (val status = state.status) {
        PlannerStatus.Locating -> Waiting(stringResource(Res.string.planner_locating), modifier)
        PlannerStatus.Routing -> Waiting(stringResource(Res.string.planner_routing), modifier)
        is PlannerStatus.Ready -> RouteSummary(status.route, state.showSteps, actions, modifier)
        is PlannerStatus.Failed -> PlanFailure(status.failure, actions, modifier)
    }
}

@Composable
private fun Waiting(message: String, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LoadingSpinner(label = message)
        Text(message, color = NeoTheme.colors.muted)
    }
}

@Composable
private fun RouteSummary(route: Route, showSteps: Boolean, actions: PlannerActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(durationLabel(route.durationSeconds), style = NeoTypography.Heading)
            StatusBadge(tone = StatusTone.Neutral) { Text(distanceLabel(route.distanceMeters)) }
        }
        Button(
            onClick = actions.onStart,
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Primary,
            size = ButtonSize.Large,
            icon = NavigationIcons.forManeuver(Maneuver.Depart),
        ) { Text(stringResource(Res.string.planner_start)) }
        Button(
            onClick = actions.onToggleSteps,
            variant = ButtonVariant.Ghost,
            size = ButtonSize.Small,
            icon = if (showSteps) NavigationIcons.ChevronDown else NavigationIcons.ChevronUp,
        ) { Text(stringResource(if (showSteps) Res.string.planner_hide_steps else Res.string.planner_show_steps)) }
        if (showSteps) RouteSteps(route)
    }
}

@Composable
private fun PlanFailure(failure: PlannerFailure, actions: PlannerActions, modifier: Modifier) {
    val message = failure.message()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(message.title, style = NeoTypography.BodyLarge)
            Text(message.hint, color = NeoTheme.colors.muted, style = NeoTypography.BodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val openRegions = actions.onOpenRegions
            if (failure == PlannerFailure.NoRoutingData && openRegions != null) {
                Button(onClick = openRegions, variant = ButtonVariant.Primary) { Text(stringResource(Res.string.planner_open_regions)) }
            }
            Button(onClick = actions.onRetry) { Text(stringResource(Res.string.planner_retry)) }
        }
    }
}

private class FailureMessage(val title: String, val hint: String)

@Composable
private fun PlannerFailure.message(): FailureMessage = when (this) {
    PlannerFailure.NoLocation -> FailureMessage(
        stringResource(Res.string.planner_error_no_location_title),
        stringResource(Res.string.planner_error_no_location_hint),
    )
    PlannerFailure.NoRoutingData -> FailureMessage(
        stringResource(Res.string.planner_error_no_data_title),
        stringResource(Res.string.planner_error_no_data_hint),
    )
    PlannerFailure.PointNotRoutable -> FailureMessage(
        stringResource(Res.string.planner_error_not_routable_title),
        stringResource(Res.string.planner_error_not_routable_hint),
    )
    PlannerFailure.NoPathFound -> FailureMessage(
        stringResource(Res.string.planner_error_no_path_title),
        stringResource(Res.string.planner_error_no_path_hint),
    )
    is PlannerFailure.Error -> FailureMessage(stringResource(Res.string.planner_error_other_title), message)
}
