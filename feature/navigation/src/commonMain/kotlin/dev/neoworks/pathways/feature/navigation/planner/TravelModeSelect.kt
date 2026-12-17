package dev.neoworks.pathways.feature.navigation.planner

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.neoworks.pathways.core.model.TravelMode
import dev.neoworks.pathways.feature.navigation.resources.Res
import dev.neoworks.pathways.feature.navigation.resources.travel_mode_bike
import dev.neoworks.pathways.feature.navigation.resources.travel_mode_car
import dev.neoworks.pathways.feature.navigation.resources.travel_mode_foot
import dev.neoworks.pathways.feature.navigation.resources.travel_mode_label
import dev.neoworks.pathways.feature.navigation.ui.NavigationIcons
import dev.neoworks.ui.Select
import dev.neoworks.ui.SelectOption
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The travel mode choice: car, bike or on foot. */
@Composable
internal fun TravelModeSelect(selected: TravelMode, onSelected: (TravelMode) -> Unit, modifier: Modifier = Modifier) {
    val options = TravelMode.entries.map { mode ->
        SelectOption(value = mode.name, label = stringResource(mode.label()), icon = NavigationIcons.forTravelMode(mode))
    }
    Select(
        value = selected.name,
        onChange = { name -> onSelected(TravelMode.valueOf(name)) },
        options = options,
        modifier = modifier,
        placeholder = stringResource(Res.string.travel_mode_label),
    )
}

private fun TravelMode.label(): StringResource = when (this) {
    TravelMode.Car -> Res.string.travel_mode_car
    TravelMode.Bike -> Res.string.travel_mode_bike
    TravelMode.Foot -> Res.string.travel_mode_foot
}
