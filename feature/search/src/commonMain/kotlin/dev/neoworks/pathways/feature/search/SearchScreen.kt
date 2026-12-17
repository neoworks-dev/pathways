package dev.neoworks.pathways.feature.search

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.core.model.Place
import dev.neoworks.ui.Button
import dev.neoworks.ui.Text

// TODO(search): query field, results sorted by relevance and distance.
@Composable
internal fun SearchScreen(onBack: () -> Unit, onPlaceSelected: (Place) -> Unit) {
    Button(onClick = onBack) { Text("Search — back") }
}
