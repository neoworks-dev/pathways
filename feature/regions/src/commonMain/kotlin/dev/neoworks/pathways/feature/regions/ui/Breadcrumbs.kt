package dev.neoworks.pathways.feature.regions.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.feature.regions.Crumb
import dev.neoworks.pathways.feature.regions.resources.Res
import dev.neoworks.pathways.feature.regions.resources.breadcrumb_root
import dev.neoworks.ui.Icon
import dev.neoworks.ui.LocalTextStyle
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The path from the top of the catalog to the open folder; every part but the last takes you back to it. */
@Composable
internal fun Breadcrumbs(crumbs: List<Crumb>, onOpen: (RegionId?) -> Unit, modifier: Modifier = Modifier) {
    val colors = NeoTheme.colors
    val style = LocalTextStyle.current.merge(NeoTypography.Caption)
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.breadcrumb_root),
            modifier = Modifier.clickable(role = Role.Button) { onOpen(null) }.padding(vertical = 8.dp),
            color = if (crumbs.isEmpty()) colors.text else colors.muted,
            style = if (crumbs.isEmpty()) style.copy(fontWeight = FontWeight.SemiBold) else style,
            maxLines = 1,
        )
        crumbs.forEachIndexed { index, crumb ->
            Icon(RegionIcons.CaretRight, contentDescription = null, size = 12.dp, tint = colors.faint)
            val isLast = index == crumbs.lastIndex
            Text(
                text = crumb.name,
                modifier = Modifier.clickable(enabled = !isLast, role = Role.Button) { onOpen(crumb.id) }.padding(vertical = 8.dp),
                color = if (isLast) colors.text else colors.muted,
                style = if (isLast) style.copy(fontWeight = FontWeight.SemiBold) else style,
                maxLines = 1,
            )
        }
    }
}
