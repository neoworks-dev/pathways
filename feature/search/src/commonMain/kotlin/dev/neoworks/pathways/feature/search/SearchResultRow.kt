package dev.neoworks.pathways.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.neoworks.pathways.core.model.PlaceCategory
import dev.neoworks.pathways.feature.search.resources.Res
import dev.neoworks.pathways.feature.search.resources.category_address
import dev.neoworks.pathways.feature.search.resources.category_city
import dev.neoworks.pathways.feature.search.resources.category_food
import dev.neoworks.pathways.feature.search.resources.category_fuel
import dev.neoworks.pathways.feature.search.resources.category_health
import dev.neoworks.pathways.feature.search.resources.category_leisure
import dev.neoworks.pathways.feature.search.resources.category_lodging
import dev.neoworks.pathways.feature.search.resources.category_other
import dev.neoworks.pathways.feature.search.resources.category_shop
import dev.neoworks.pathways.feature.search.resources.category_street
import dev.neoworks.pathways.feature.search.resources.category_suburb
import dev.neoworks.pathways.feature.search.resources.category_town
import dev.neoworks.pathways.feature.search.resources.category_transport
import dev.neoworks.pathways.feature.search.resources.category_village
import dev.neoworks.pathways.feature.search.resources.distance_kilometers
import dev.neoworks.pathways.feature.search.resources.distance_meters
import dev.neoworks.pathways.feature.search.resources.result_subtitle_separator
import dev.neoworks.ui.IconCircle
import dev.neoworks.ui.ListRow
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One found place: name, "category · address" and, when the position is known, the distance. */
@Composable
internal fun SearchResultRow(result: SearchResult, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val place = result.place
    val category = stringResource(categoryLabel(place.category))
    ListRow(
        title = place.name,
        modifier = modifier,
        subtitle = place.address?.let { stringResource(Res.string.result_subtitle_separator, category, it) } ?: category,
        onClick = onClick,
        leading = { IconCircle(SearchIcons.MapPin) },
        trailing = result.distanceMeters?.let { meters -> { Text(distanceText(meters), color = NeoTheme.colors.muted, maxLines = 1) } },
    )
}

@Composable
private fun distanceText(meters: Double): String = when (val label = distanceLabel(meters)) {
    is DistanceLabel.Meters -> stringResource(Res.string.distance_meters, label.value)
    is DistanceLabel.Kilometers -> stringResource(Res.string.distance_kilometers, label.text)
}

private fun categoryLabel(category: PlaceCategory): StringResource = when (category) {
    PlaceCategory.City -> Res.string.category_city
    PlaceCategory.Town -> Res.string.category_town
    PlaceCategory.Village -> Res.string.category_village
    PlaceCategory.Suburb -> Res.string.category_suburb
    PlaceCategory.Street -> Res.string.category_street
    PlaceCategory.Address -> Res.string.category_address
    PlaceCategory.Food -> Res.string.category_food
    PlaceCategory.Shop -> Res.string.category_shop
    PlaceCategory.Transport -> Res.string.category_transport
    PlaceCategory.Fuel -> Res.string.category_fuel
    PlaceCategory.Lodging -> Res.string.category_lodging
    PlaceCategory.Health -> Res.string.category_health
    PlaceCategory.Leisure -> Res.string.category_leisure
    PlaceCategory.Other -> Res.string.category_other
}
