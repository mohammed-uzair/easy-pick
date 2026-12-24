package com.mohammeduzair.easypick.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.designsystem.CountDisplay
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.designsystem.LoadingState
import com.mohammeduzair.easypick.core.designsystem.MessageState
import com.mohammeduzair.easypick.core.designsystem.OfflineBanner
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.readableWidth
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.toUiText

@Composable
internal fun StatisticsRoute(
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Papers saved elsewhere show up when the screen is shown again.
    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(StatisticsIntent.ScreenResumed)
        onPauseOrDispose {}
    }
    StatisticsScreen(state, viewModel::onIntent, modifier)
}

@Composable
internal fun StatisticsScreen(
    state: StatisticsState,
    onIntent: (StatisticsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(title = stringResource(R.string.statistics_title), onBack = null, backDescription = "")
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .readableWidth(),
        ) {
            RangeChips(state.range, onIntent)
            Body(state, onIntent, Modifier.fillMaxWidth().weight(1f))
        }
    }
    if (state.isPickingDates) {
        StatisticsDatePicker(state.today, state.range as? StatisticsRange.Between, onIntent)
    }
}

/** What is below the chips. Data wins over an error and over loading. */
@Composable
private fun Body(
    state: StatisticsState,
    onIntent: (StatisticsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    when {
        !state.days.isNullOrEmpty() -> {
            Chart(state, onIntent, modifier)
        }

        error != null -> {
            MessageState(
                title = stringResource(R.string.statistics_failed),
                message = error.toUiText().asString(),
                modifier = modifier,
                actionLabel = stringResource(R.string.statistics_retry),
                onAction = { onIntent(StatisticsIntent.RetryClicked) },
            )
        }

        state.isLoading -> {
            LoadingState(stringResource(R.string.statistics_loading), modifier)
        }

        else -> {
            MessageState(
                title = stringResource(R.string.statistics_empty_title),
                message = stringResource(R.string.statistics_empty),
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun RangeChips(
    range: StatisticsRange,
    onIntent: (StatisticsIntent) -> Unit,
) {
    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = EasyPickTheme.spacing.medium)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        // One of a set, which a chip alone would read as a check box.
        val oneOfMany = Modifier.semantics { role = Role.RadioButton }
        QUICK_RANGE_DAYS.forEach { days ->
            FilterChip(
                modifier = oneOfMany,
                selected = range == StatisticsRange.LastDays(days),
                onClick = { onIntent(StatisticsIntent.LastDaysClicked(days)) },
                label = { Text(pluralStringResource(R.plurals.statistics_days, days, formattedNumber(days))) },
            )
        }
        FilterChip(
            modifier = oneOfMany,
            selected = range is StatisticsRange.Between,
            onClick = { onIntent(StatisticsIntent.CustomClicked) },
            label = { Text(stringResource(R.string.statistics_custom)) },
        )
    }
}

/** The total and the chart. While another range loads or after it failed, they still show the old one. */
@Composable
private fun Chart(
    state: StatisticsState,
    onIntent: (StatisticsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        if (state.isLoading) {
            val description = stringResource(R.string.statistics_loading)
            LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = description })
        }
        state.error?.let { error ->
            OfflineBanner(
                text = error.toUiText().asString(),
                actionLabel = stringResource(R.string.statistics_retry),
                onAction = { onIntent(StatisticsIntent.RetryClicked) },
            )
        }
        CountDisplay(
            label = stringResource(R.string.statistics_total_label),
            // A year of sheets is far below the limit of an Int.
            count = state.total.toInt(),
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(EasyPickTheme.spacing.medium)
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
        state.days?.let { days ->
            LineChart(days, state.total, Modifier.fillMaxWidth().padding(EasyPickTheme.spacing.medium))
        }
    }
}

private class StatisticsStateProvider : PreviewParameterProvider<StatisticsState> {
    override val values =
        with(StatisticsSamples) {
            sequenceOf(loading, content, refreshing, staleContent, singleDay, empty, failed)
        }
}

@PreviewLightDark
@Composable
private fun StatisticsScreenPreview(
    @PreviewParameter(StatisticsStateProvider::class) state: StatisticsState,
) {
    EasyPickTheme { StatisticsScreen(state, onIntent = {}) }
}
