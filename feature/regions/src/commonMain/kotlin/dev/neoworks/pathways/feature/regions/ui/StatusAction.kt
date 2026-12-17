package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.regions.RegionStatus
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.action_cancel_download
import dev.neoworks.pathways.feature.regions.resources.action_dismiss
import dev.neoworks.pathways.feature.regions.resources.action_download
import dev.neoworks.pathways.feature.regions.resources.action_retry
import dev.neoworks.pathways.feature.regions.resources.action_update
import dev.neoworks.pathways.feature.regions.resources.percent
import dev.neoworks.pathways.feature.regions.resources.status_installed
import dev.neoworks.pathways.feature.regions.resources.status_installing
import dev.neoworks.pathways.feature.regions.resources.status_waiting
import dev.neoworks.ui.Button
import dev.neoworks.ui.ButtonSize
import dev.neoworks.ui.ButtonVariant
import dev.neoworks.ui.Icon
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.StatusBadge
import dev.neoworks.ui.StatusTone
import dev.neoworks.ui.Text
import org.jetbrains.compose.resources.stringResource

/**
 * What a region's [status] offers on its row: the button to start, the badge for a finished state,
 * or progress with a way to stop. Shows nothing for grouping nodes.
 *
 * @param showInstalledBadge False in the downloaded list, where everything is installed anyway.
 */
@Composable
internal fun StatusAction(status: RegionStatus, onDownload: () -> Unit, onCancel: () -> Unit, showInstalledBadge: Boolean = true) {
    when (status) {
        RegionStatus.NotDownloadable -> Unit
        RegionStatus.Available -> Button(onClick = onDownload, size = ButtonSize.Small, icon = RegionIcons.Download) {
            Text(stringResource(Res.string.action_download))
        }
        RegionStatus.Installed -> if (showInstalledBadge) {
            StatusBadge(tone = StatusTone.Green) {
                Icon(RegionIcons.Check, contentDescription = null, size = 10.dp)
                Text(stringResource(Res.string.status_installed))
            }
        }
        is RegionStatus.UpdateAvailable -> Button(onClick = onDownload, variant = ButtonVariant.Primary, size = ButtonSize.Small) {
            Text(stringResource(Res.string.action_update))
        }
        RegionStatus.Queued -> ActiveStatus(onCancel) {
            StatusBadge { Text(stringResource(Res.string.status_waiting)) }
        }
        is RegionStatus.Downloading -> ActiveStatus(onCancel) {
            Text(stringResource(Res.string.percent, (status.fraction * PERCENT).toInt()), color = NeoTheme.colors.muted)
        }
        RegionStatus.Installing -> ActiveStatus(onCancel) {
            StatusBadge(tone = StatusTone.Blue) { Text(stringResource(Res.string.status_installing)) }
        }
        is RegionStatus.Failed -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onDownload, size = ButtonSize.Small) { Text(stringResource(Res.string.action_retry)) }
            IconButton(RegionIcons.Close, stringResource(Res.string.action_dismiss), onClick = onCancel, size = ButtonSize.Small)
        }
    }
}

@Composable
private fun ActiveStatus(onCancel: () -> Unit, label: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        label()
        IconButton(RegionIcons.Close, stringResource(Res.string.action_cancel_download), onClick = onCancel, size = ButtonSize.Small)
    }
}

private const val PERCENT = 100
