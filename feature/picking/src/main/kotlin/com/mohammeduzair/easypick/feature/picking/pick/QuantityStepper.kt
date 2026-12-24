package com.mohammeduzair.easypick.feature.picking.pick

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.tabular
import com.mohammeduzair.easypick.core.domain.asciiDigits
import com.mohammeduzair.easypick.feature.picking.R
import kotlinx.coroutines.delay
import java.util.Locale

private const val MAX_DIGITS = 4
private const val MAX_AMOUNT = 9999
private const val REPEAT_MILLIS = 100L

/** Digits only and at most [MAX_DIGITS]. A longer saved amount can still be shortened. */
private val digitsOnly =
    InputTransformation {
        val tooLong = length > MAX_DIGITS && length > originalText.length
        if (tooLong || !asCharSequence().all { it.isDigit() }) revertAllChanges()
    }

/**
 * Shows any typed or saved digit in the digits of the app language. The text itself stays as it was
 * entered, and each digit is replaced on its own so that the cursor doesn't move.
 */
private fun localDigits(locale: Locale) =
    OutputTransformation {
        val shown = formattedId(asCharSequence().toString(), locale)
        shown.forEachIndexed { index, digit ->
            if (charAt(index) != digit) replace(index, index + 1, digit.toString())
        }
    }

/** What tells the two fields of the sheet apart. */
internal data class StepperField(
    val label: String,
    val decrease: String,
    val increase: String,
    /** The keyboard offers "done" instead of "next". */
    val isLast: Boolean = false,
    val focus: FocusRequester = FocusRequester(),
)

/**
 * Minus, a field for digits and plus. The buttons repeat while they are held.
 *
 * @param onSubmit the keyboard action of the field, also for Enter of a hardware keyboard or scanner gun.
 */
@Composable
internal fun QuantityStepper(
    text: TextFieldState,
    field: StepperField,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    fun step(by: Int) {
        val current =
            text.text
                .toString()
                .asciiDigits()
                .toIntOrNull() ?: 0
        text.setTextAndPlaceCursorAtEnd((current + by).coerceIn(0, MAX_AMOUNT).toString())
    }
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(R.drawable.ic_pick_minus, field.decrease, enabled, onStep = { step(-1) })
        OutlinedTextField(
            state = text,
            modifier = Modifier.weight(1f).focusRequester(field.focus).onEnter(onSubmit),
            enabled = enabled,
            label = { Text(field.label) },
            textStyle =
                MaterialTheme.typography.headlineSmall
                    .tabular()
                    .copy(textAlign = TextAlign.Center),
            inputTransformation = digitsOnly,
            outputTransformation = remember(locale) { localDigits(locale) },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = if (field.isLast) ImeAction.Done else ImeAction.Next,
                ),
            onKeyboardAction = { onSubmit() },
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        StepButton(R.drawable.ic_pick_plus, field.increase, enabled, onStep = { step(1) })
    }
}

private fun Modifier.onEnter(action: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
        // A held key repeats, which must not confirm the products that follow.
        if (enter && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) action()
        enter
    }

@Composable
private fun StepButton(
    @DrawableRes icon: Int,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val longPress = LocalViewConfiguration.current.longPressTimeoutMillis
    val currentOnStep by rememberUpdatedState(onStep)
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        // A click comes before this runs, so it has already seen the flag.
        repeated = false
        if (!pressed) return@LaunchedEffect
        delay(longPress)
        while (true) {
            repeated = true
            currentOnStep()
            delay(REPEAT_MILLIS)
        }
    }
    FilledTonalIconButton(
        // Releasing after a repeat is a click too, which must not add one more.
        onClick = { if (!repeated) onStep() },
        modifier = modifier.size(EasyPickTheme.spacing.touchTarget),
        enabled = enabled,
        interactionSource = source,
    ) {
        Icon(painterResource(icon), contentDescription = description)
    }
}

@PreviewLightDark
@Composable
private fun QuantityStepperPreview() {
    EasyPickTheme {
        Surface {
            QuantityStepper(
                text = rememberTextFieldState("12"),
                field = StepperField("Pieces", "One piece less", "One piece more"),
                onSubmit = {},
            )
        }
    }
}
