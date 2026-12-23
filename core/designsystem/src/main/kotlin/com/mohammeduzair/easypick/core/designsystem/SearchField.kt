package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark

/**
 * The field owns its text, because the query comes back from the caller only after the next key press.
 * A query the field didn't report itself, such as a cleared or dictated one, replaces the text.
 */
@Composable
fun SearchField(
    query: String,
    actions: SearchActions,
    label: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val textState = rememberTextFieldState(query)
    SyncQuery(textState, query, actions.onQueryChange)
    OutlinedTextField(
        state = textState,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { actions.onSubmit() },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = CircleShape,
    )
}

/** What the field has told the caller, to tell its own echo from a new query. */
private class Reported(
    var last: String,
) {
    val pending = mutableListOf<String>()
}

@Composable
private fun SyncQuery(
    textState: TextFieldState,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val reported = remember(textState) { Reported(textState.text.toString()) }
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { text ->
            if (text != reported.last) {
                reported.last = text
                reported.pending += text
                currentOnQueryChange(text)
            }
        }
    }
    SideEffect(query) {
        val echo = reported.pending.indexOf(query)
        if (echo >= 0) {
            // The caller may skip values, so everything older than the echo is settled too.
            reported.pending.subList(0, echo + 1).clear()
        } else if (query != textState.text.toString()) {
            reported.pending.clear()
            reported.last = query
            textState.setTextAndPlaceCursorAtEnd(query)
        }
    }
}

@PreviewLightDark
@Composable
private fun SearchFieldPreview() {
    EasyPickTheme { SearchField(query = "North", actions = SearchActions({}, {}), label = "Search") }
}
