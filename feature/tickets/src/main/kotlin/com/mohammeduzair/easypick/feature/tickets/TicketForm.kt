package com.mohammeduzair.easypick.feature.tickets

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.readableWidth
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.toUiText

private const val MIN_TEXT_LINES = 4

/** The order in which the types are offered. */
private val TYPES =
    listOf(TicketType.BUG, TicketType.CRASH, TicketType.UI_FIX, TicketType.FEATURE, TicketType.FEEDBACK)

@Composable
internal fun TicketForm(
    state: TicketState,
    onIntent: (TicketIntent) -> Unit,
    onPickPictures: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
    ) {
        Text(
            text = stringResource(R.string.ticket_heading),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        TypeChips(state.type, enabled = !state.isSending, onIntent = onIntent)
        DescriptionField(state.description, enabled = !state.isSending, onIntent = onIntent)
        TicketPictures(state, onIntent, onPickPictures)
        state.error?.let {
            ErrorBanner(it, canRetry = state.canSend, onRetry = { onIntent(TicketIntent.RetryClicked) })
        }
        SendButton(state, onClick = { onIntent(TicketIntent.SendClicked) })
    }
}

@Composable
private fun TypeChips(
    selected: TicketType,
    enabled: Boolean,
    onIntent: (TicketIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        TYPES.forEach { type ->
            FilterChip(
                // One of a set, which a chip alone would read as a check box.
                modifier = Modifier.semantics { role = Role.RadioButton },
                selected = type == selected,
                onClick = { onIntent(TicketIntent.TypeSelected(type)) },
                label = { Text(stringResource(type.labelRes())) },
                enabled = enabled,
                leadingIcon =
                    if (type == selected) {
                        { Icon(painterResource(R.drawable.ic_ticket_check), contentDescription = null) }
                    } else {
                        null
                    },
            )
        }
    }
}

@StringRes
private fun TicketType.labelRes(): Int =
    when (this) {
        TicketType.BUG -> R.string.ticket_type_bug
        TicketType.CRASH -> R.string.ticket_type_crash
        TicketType.UI_FIX -> R.string.ticket_type_ui_issue
        TicketType.FEATURE -> R.string.ticket_type_feature
        TicketType.FEEDBACK -> R.string.ticket_type_feedback
    }

/** The field owns its text. Feeding it from the ViewModel's flow would lose characters while typing. */
@Composable
private fun DescriptionField(
    initialText: String,
    enabled: Boolean,
    onIntent: (TicketIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textState = rememberTextFieldState(initialText)
    val currentOnIntent by rememberUpdatedState(onIntent)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }
            .collect { currentOnIntent(TicketIntent.DescriptionChanged(it)) }
    }
    OutlinedTextField(
        state = textState,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(R.string.ticket_description)) },
        supportingText = {
            val length = formattedNumber(textState.text.length)
            Text(stringResource(R.string.ticket_counter, length, formattedNumber(MAX_DESCRIPTION_LENGTH)))
        },
        inputTransformation = InputTransformation.maxLengthTrim(MAX_DESCRIPTION_LENGTH),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = MIN_TEXT_LINES),
    )
}

@Composable
private fun ErrorBanner(
    error: AppError,
    canRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = EasyPickTheme.spacing.medium,
                    vertical = EasyPickTheme.spacing.small,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error.toUiText().asString(),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = onRetry, enabled = canRetry) { Text(stringResource(R.string.ticket_retry)) }
        }
    }
}

@Composable
private fun SendButton(
    state: TicketState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sending = stringResource(R.string.ticket_sending)
    // A busy button ignores taps without greying out.
    Button(
        onClick = { if (!state.isSending) onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = EasyPickTheme.spacing.touchTarget),
        enabled = state.canSend,
    ) {
        if (state.isSending) {
            CircularProgressIndicator(
                modifier =
                    Modifier.size(ButtonDefaults.IconSize).semantics {
                        contentDescription = sending
                        liveRegion = LiveRegionMode.Polite
                    },
                color = LocalContentColor.current,
                strokeWidth = EasyPickTheme.spacing.extraSmall / 2,
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(stringResource(R.string.ticket_send), style = MaterialTheme.typography.titleMedium)
    }
}
