package dev.neoworks.pathways.feature.navigation.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.Route
import dev.neoworks.pathways.core.model.RouteInstruction
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.pathways.feature.navigation.ui.distanceLabel
import dev.neoworks.pathways.feature.navigation.ui.maneuverPhrase
import dev.neoworks.ui.Icon
import dev.neoworks.ui.ListRow

/** The turn-by-turn list of a planned route. Scrolls inside a limited height so the panel stays small. */
@Composable
internal fun RouteSteps(route: Route, modifier: Modifier = Modifier) {
    LazyColumn(modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(route.instructions) { _, instruction -> StepRow(instruction) }
    }
}

@Composable
private fun StepRow(instruction: RouteInstruction) {
    ListRow(
        title = maneuverPhrase(instruction.maneuver, instruction.streetName, instruction.roundaboutExit).text(),
        subtitle = distanceLabel(instruction.distanceMeters).takeIf { instruction.distanceMeters > 0 },
        leading = { Icon(NavigationIcons.forManeuver(instruction.maneuver), contentDescription = null, size = 24.dp) },
    )
}
