package com.mohammeduzair.easypick.feature.settings

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mohammeduzair.easypick.core.designsystem.DialogText
import com.mohammeduzair.easypick.core.designsystem.EasyPickDialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun SettingsDialogBox(
    dialog: SettingsDialog,
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (dialog) {
        SettingsDialog.PickSalesDate -> {
            SalesDatePicker(state.salesDate, state.today, onIntent, modifier)
        }

        is SettingsDialog.DiscardPicks -> {
            EasyPickDialog(
                text =
                    DialogText(
                        title = stringResource(R.string.settings_discard_title),
                        message = stringResource(R.string.settings_discard_message),
                        confirmLabel = stringResource(R.string.settings_discard_confirm),
                        dismissLabel = stringResource(R.string.settings_cancel),
                    ),
                onConfirm = { onIntent(SettingsIntent.DiscardConfirmed) },
                onDismiss = { onIntent(SettingsIntent.DialogDismissed) },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun SalesDatePicker(
    salesDate: LocalDate,
    today: LocalDate,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = salesDate.takeIf { isSalesDateAllowed(it, today) } ?: today
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = selected.toPickerMillis(),
            yearRange = salesDateYears(today),
            selectableDates = SalesDates(today),
        )
    val dismiss = { onIntent(SettingsIntent.DialogDismissed) }
    DatePickerDialog(
        onDismissRequest = dismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis == null) dismiss() else onIntent(SettingsIntent.SalesDatePicked(pickerDate(millis)))
                },
            ) { Text(stringResource(R.string.settings_ok)) }
        },
        modifier = modifier,
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.settings_cancel)) } },
    ) {
        DatePicker(state = pickerState)
    }
}

/** Greys out every day a picker can't work on. */
internal class SalesDates(
    private val today: LocalDate,
) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean = isSalesDateAllowed(pickerDate(utcTimeMillis), today)

    override fun isSelectableYear(year: Int): Boolean = year in salesDateYears(today)
}

// The date picker counts in UTC, whatever the zone of the device.
internal fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun pickerDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
