package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.runtime.Composable
import dev.neoworks.pathways.feature.regions.DeletionRequest
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.delete_confirm
import dev.neoworks.pathways.feature.regions.resources.delete_keep
import dev.neoworks.pathways.feature.regions.resources.delete_message
import dev.neoworks.pathways.feature.regions.resources.delete_title
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.NeoDialog
import dev.neoworks.ui.Text
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DeleteDialog(request: DeletionRequest, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    NeoDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.delete_title, request.name),
        message = stringResource(Res.string.delete_message, formatSize(request.sizeBytes)),
    ) {
        Button(onClick = onDismiss, variant = ButtonVariant.Ghost) { Text(stringResource(Res.string.delete_keep)) }
        Button(onClick = onConfirm, variant = ButtonVariant.Danger) { Text(stringResource(Res.string.delete_confirm)) }
    }
}
