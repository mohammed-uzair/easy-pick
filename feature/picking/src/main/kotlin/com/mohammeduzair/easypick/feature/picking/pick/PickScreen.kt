package com.mohammeduzair.easypick.feature.picking.pick

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.PrimaryButton
import com.mohammeduzair.easypick.core.designsystem.announcedTitle
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.domain.displayedName
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import com.mohammeduzair.easypick.core.ui.QuantityText
import com.mohammeduzair.easypick.core.ui.StatusChip
import com.mohammeduzair.easypick.feature.picking.R

@Composable
internal fun PickRoute(
    viewModel: PickViewModel,
    onClose: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PickEffect.Close -> onClose()
            is PickEffect.Moved -> onMove(effect.productNumber)
        }
    }
    PickScreen(state, viewModel::onIntent, modifier)
}

/** The content of the bottom sheet. */
@Composable
internal fun PickScreen(
    state: PickState,
    onIntent: (PickIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) {
        Box(modifier.fillMaxWidth().padding(EasyPickTheme.spacing.extraLarge), Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        PickContent(state, onIntent, modifier)
    }
}

@Composable
private fun PickContent(
    state: PickState,
    onIntent: (PickIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val name = displayedName(state.name, state.nameArabic, locale.language == "ar")
    val title = stringResource(R.string.pick_title, formattedId(state.productNumber), name)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Said when the sheet or pane appears, and again for each further product.
                .announcedTitle(title)
                // Up and Down change the product from any field or button, without saving.
                .onPreviewKeyEvent { event ->
                    val intent =
                        when (event.key) {
                            Key.DirectionUp -> PickIntent.PreviousClicked
                            Key.DirectionDown -> PickIntent.SkipClicked
                            else -> null
                        }
                    if (intent != null && event.type == KeyEventType.KeyDown) onIntent(intent)
                    intent != null
                }.verticalScroll(rememberScrollState())
                .padding(horizontal = EasyPickTheme.spacing.medium)
                .padding(bottom = EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.compact),
    ) {
        ProductDetails(state, title)
        // New fields for each product, filled with its saved amounts.
        key(state.productNumber) { Entry(state, onIntent) }
    }
}

@Composable
private fun ProductDetails(
    state: PickState,
    title: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(state.status)
            Text(stringResource(R.string.pick_units_per_crate, formattedNumber(state.unitsPerCrate)))
            Stock(stringResource(R.string.pick_truck), state.truckStock)
            Stock(stringResource(R.string.pick_fresh), state.freshLoad)
            state.targetUnits?.let {
                Text(pluralStringResource(R.plurals.pick_target, it, formattedNumber(it)))
            }
        }
    }
}

@Composable
private fun Stock(
    label: String,
    quantity: Quantity,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.extraSmall)) {
        Text(label, Modifier.alignByBaseline())
        QuantityText(quantity, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium)
    }
}

/** The text fields of one product. */
private class Fields(
    val crates: TextFieldState,
    val pieces: TextFieldState,
) {
    val piecesFocus = FocusRequester()

    fun fill(quantity: Quantity) {
        crates.setTextAndPlaceCursorAtEnd(quantity.crates.toString())
        pieces.setTextAndPlaceCursorAtEnd(quantity.pieces.toString())
    }

    fun toPieces() {
        piecesFocus.requestFocus()
        pieces.edit { selectAll() }
    }
}

/** The two amounts of one product, what they add up to and where to go next. */
@Composable
private fun Entry(
    state: PickState,
    onIntent: (PickIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val number = state.productNumber
    val fields = remember { Fields(TextFieldState(state.crates), TextFieldState(state.pieces)) }
    val currentOnIntent by rememberUpdatedState(onIntent)
    val editable = !state.isLocked
    val confirm = {
        val crates = fields.crates.text.toString()
        onIntent(PickIntent.ConfirmClicked(number, crates, fields.pieces.text.toString()))
    }
    val lockedFocus = remember { FocusRequester() }
    // Locked fields take no focus, so the column does, and Up and Down keep working.
    SideEffect(fields, editable) { if (editable) fields.toPieces() else lockedFocus.requestFocus() }
    LaunchedEffect(fields) {
        snapshotFlow { fields.crates.text.toString() to fields.pieces.text.toString() }
            .collect { (crates, pieces) -> currentOnIntent(PickIntent.QuantityEdited(number, crates, pieces)) }
    }
    Column(
        modifier = modifier.focusRequester(lockedFocus).focusable(enabled = !editable),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.compact),
    ) {
        Amounts(fields, editable, confirm)
        EntrySummary(state)
        state.targetFill?.let { target ->
            FillTargetButton(
                onClick = {
                    fields.fill(target)
                    onIntent(PickIntent.FillTargetClicked(number))
                },
            )
        }
        Actions(editable, onConfirm = confirm, onIntent = onIntent)
    }
}

@Composable
private fun Amounts(
    fields: Fields,
    enabled: Boolean,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.compact)) {
        QuantityStepper(
            text = fields.crates,
            field =
                StepperField(
                    label = stringResource(R.string.pick_crates),
                    decrease = stringResource(R.string.pick_crates_less),
                    increase = stringResource(R.string.pick_crates_more),
                ),
            onSubmit = fields::toPieces,
            enabled = enabled,
        )
        QuantityStepper(
            text = fields.pieces,
            field =
                StepperField(
                    label = stringResource(R.string.pick_pieces),
                    decrease = stringResource(R.string.pick_pieces_less),
                    increase = stringResource(R.string.pick_pieces_more),
                    isLast = true,
                    focus = fields.piecesFocus,
                ),
            onSubmit = onConfirm,
            enabled = enabled,
        )
    }
}

@Composable
private fun EntrySummary(
    state: PickState,
    modifier: Modifier = Modifier,
) {
    val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        state.entered?.let { entered ->
            Text(
                text =
                    stringResource(
                        R.string.pick_total,
                        pluralStringResource(R.plurals.pick_crates, entered.crates, formattedNumber(entered.crates)),
                        pluralStringResource(R.plurals.pick_pieces, entered.pieces, formattedNumber(entered.pieces)),
                        pluralStringResource(
                            R.plurals.pick_units,
                            state.enteredUnits,
                            formattedNumber(state.enteredUnits),
                        ),
                    ),
                modifier = live,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (state.hasInvalidUnits) {
            Text(stringResource(R.string.pick_invalid_units), live, color = MaterialTheme.colorScheme.error)
        }
        if (state.isLocked) Text(stringResource(R.string.pick_locked), live)
    }
}

@Composable
private fun FillTargetButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = EasyPickTheme.spacing.touchTarget),
    ) {
        Text(stringResource(R.string.pick_fill_target))
    }
}

@Composable
private fun Actions(
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onIntent: (PickIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        if (canConfirm) {
            PrimaryButton(stringResource(R.string.pick_confirm), onConfirm, Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
            val button = Modifier.weight(1f).heightIn(min = EasyPickTheme.spacing.touchTarget)
            OutlinedButton(onClick = { onIntent(PickIntent.PreviousClicked) }, modifier = button) {
                Text(stringResource(R.string.pick_previous))
            }
            OutlinedButton(onClick = { onIntent(PickIntent.SkipClicked) }, modifier = button) {
                Text(stringResource(R.string.pick_skip))
            }
        }
    }
}

private class PickStateProvider : PreviewParameterProvider<PickState> {
    override val values =
        with(PickSamples) { sequenceOf(loading, untouched, content, fillTarget, invalidUnits, locked) }
}

@PreviewLightDark
@Composable
private fun PickScreenPreview(
    @PreviewParameter(PickStateProvider::class) state: PickState,
) {
    EasyPickTheme { PickScreen(state, onIntent = {}) }
}
