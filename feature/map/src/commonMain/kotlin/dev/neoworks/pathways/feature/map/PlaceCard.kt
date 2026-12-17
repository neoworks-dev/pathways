package dev.neoworks.pathways.feature.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.map.resources.Res
import dev.neoworks.pathways.feature.map.resources.map_place_close
import dev.neoworks.pathways.feature.map.resources.map_place_coordinates
import dev.neoworks.pathways.feature.map.resources.map_place_dropped_pin
import dev.neoworks.pathways.feature.map.resources.map_place_route
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Card
import dev.neoworks.ui.CardSurface
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.LocalTextStyle
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.neoShadow
import dev.neoworks.ui.tokens.NeoRadius
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** What is at the selected point: name and address, or the coordinates, and the button to route there. */
@Composable
internal fun PlaceCard(place: SelectedPlace, onRoute: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.neoShadow(NeoTheme.shadows.overlay, RoundedCornerShape(NeoRadius.Card)),
        surface = CardSurface.Elevated,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = place.name ?: stringResource(Res.string.map_place_dropped_pin),
                        style = NeoTypography.Title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = place.address ?: coordinates(place),
                        color = NeoTheme.colors.muted,
                        style = LocalTextStyle.current.merge(NeoTypography.Caption.copy(fontWeight = FontWeight.Normal)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(MapIcons.X, stringResource(Res.string.map_place_close), onClose)
            }
            Button(onClick = onRoute, modifier = Modifier.fillMaxWidth(), variant = ButtonVariant.Primary, icon = MapIcons.Route) {
                Text(stringResource(Res.string.map_place_route))
            }
        }
    }
}

@Composable
private fun coordinates(place: SelectedPlace): String =
    stringResource(Res.string.map_place_coordinates, coordinateText(place.point.latitude), coordinateText(place.point.longitude))
