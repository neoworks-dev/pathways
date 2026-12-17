package dev.neoworks.pathways.feature.regions

import androidx.compose.runtime.Composable
import dev.neoworks.ui.Button
import dev.neoworks.ui.Text

// TODO(regions): catalog tree (continent → country → region), downloads, installed regions.
@Composable
internal fun RegionsScreen(onBack: () -> Unit) {
    Button(onClick = onBack) { Text("Regions — back") }
}
