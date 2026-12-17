package dev.neoworks.pathways.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.neoworks.pathways.feature.search.resources.Res
import dev.neoworks.pathways.feature.search.resources.search_back
import dev.neoworks.pathways.feature.search.resources.search_clear
import dev.neoworks.pathways.feature.search.resources.search_placeholder
import dev.neoworks.ui.Icon
import dev.neoworks.ui.IconButton
import dev.neoworks.ui.LocalTextStyle
import dev.neoworks.ui.NeoTheme
import dev.neoworks.ui.Text
import dev.neoworks.ui.tokens.NeoRadius
import dev.neoworks.ui.tokens.NeoTypography
import org.jetbrains.compose.resources.stringResource

/** The header of the search screen: a back button and the query field, focused on arrival. */
@Composable
internal fun SearchField(initialQuery: String, onQueryChange: (String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val text = rememberTextFieldState(initialQuery)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(text) {
        snapshotFlow { text.text.toString() }.collect(onQueryChange)
    }

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(SearchIcons.CaretLeft, stringResource(Res.string.search_back), onBack)
        QueryBox(text, Modifier.weight(1f).focusRequester(focusRequester))
    }
}

@Composable
private fun QueryBox(text: TextFieldState, modifier: Modifier) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(NeoRadius.Card)
    Row(
        modifier = modifier
            .background(colors.surface, shape)
            .border(1.dp, colors.line, shape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(SearchIcons.MagnifyingGlass, contentDescription = null, tint = colors.muted)
        Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (text.text.isEmpty()) {
                Text(stringResource(Res.string.search_placeholder), color = colors.faint, maxLines = 1)
            }
            BasicTextField(
                state = text,
                modifier = Modifier.fillMaxWidth(),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = LocalTextStyle.current.merge(NeoTypography.Body).copy(color = colors.text),
                cursorBrush = SolidColor(colors.text),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        if (text.text.isNotEmpty()) {
            IconButton(SearchIcons.X, stringResource(Res.string.search_clear), onClick = { text.clearText() })
        }
    }
}
