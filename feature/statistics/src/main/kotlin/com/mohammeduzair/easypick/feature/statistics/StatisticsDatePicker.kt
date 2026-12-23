package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.StatisticsRange
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The server answers at most this many days at once. */
private const val MAX_DAYS = 366
private const val MILLIS_PER_DAY = 86_400_000L

/** The picker counts in milliseconds at midnight UTC. */
internal fun LocalDate.toPickerMillis(): Long = toEpochDay() * MILLIS_PER_DAY

private fun dateOfPickerMillis(millis: Long): LocalDate = LocalDate.ofEpochDay(millis.floorDiv(MILLIS_PER_DAY))

/** Every day up to today can be picked. */
internal fun isSelectableDay(
    millis: Long,
    today: LocalDate,
): Boolean = !dateOfPickerMillis(millis).isAfter(today)

/** Null while a day is missing or the two days span more than the server answers. */
internal fun pickedRange(
    startMillis: Long?,
    endMillis: Long?,
): StatisticsRange.Between? {
    if (startMillis == null || endMillis == null) return null
    val from = dateOfPickerMillis(startMillis)
    val to = dateOfPickerMillis(endMillis)
    return if (ChronoUnit.DAYS.between(from, to) < MAX_DAYS) StatisticsRange.Between(from, to) else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatisticsDatePicker(
    today: LocalDate,
    initial: StatisticsRange.Between?,
    onIntent: (StatisticsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectableDates =
        remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = isSelectableDay(utcTimeMillis, today)

                override fun isSelectableYear(year: Int) = year <= today.year
            }
        }
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = initial?.from?.toPickerMillis(),
            initialSelectedEndDateMillis = initial?.to?.toPickerMillis(),
            initialDisplayedMonthMillis = (initial?.from ?: today).toPickerMillis(),
            selectableDates = selectableDates,
        )
    val range = pickedRange(state.selectedStartDateMillis, state.selectedEndDateMillis)
    DatePickerDialog(
        onDismissRequest = { onIntent(StatisticsIntent.DatePickerDismissed) },
        confirmButton = {
            TextButton(
                onClick = { range?.let { onIntent(StatisticsIntent.DatesPicked(it)) } },
                enabled = range != null,
            ) { Text(stringResource(R.string.statistics_dates_confirm)) }
        },
        modifier = modifier,
        dismissButton = {
            TextButton(onClick = { onIntent(StatisticsIntent.DatePickerDismissed) }) {
                Text(stringResource(R.string.statistics_dates_cancel))
            }
        },
    ) {
        DateRangePicker(state, Modifier.weight(1f))
        if (range == null && state.selectedEndDateMillis != null) {
            Text(
                text = stringResource(R.string.statistics_dates_too_long, MAX_DAYS),
                modifier = Modifier.padding(horizontal = EasyPickTheme.spacing.medium),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
