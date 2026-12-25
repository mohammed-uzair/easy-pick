package com.mohammeduzair.easypick.feature.statistics

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakeStatisticsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class StatisticsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate(2026, 12, 23)
    private val clock = TestClock(Instant.parse("2026-12-23T10:00:00Z"))
    private val data = PapersSaved(total = 12, days = listOf(DailyPapersSaved(today, 12)))
    private val repository = FakeStatisticsRepository(data)

    private fun viewModel() = StatisticsViewModel(repository, clock, TEST_ZONE)

    @Test
    fun `starts by loading the last 30 days`() =
        runTest {
            val viewModel = viewModel()
            assertThat(viewModel.state.value.isLoading).isTrue()
            assertThat(viewModel.state.value.days).isNull()

            runCurrent()

            assertThat(repository.requestedRanges).containsExactly(StatisticsRange.LastDays(30))
            assertThat(viewModel.state.value.total).isEqualTo(12)
            assertThat(viewModel.state.value.days).containsExactlyElementsIn(data.days)
            assertThat(viewModel.state.value.isLoading).isFalse()
        }

    @Test
    fun `each chip asks for its days`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            listOf(7, 90, 30).forEach {
                viewModel.onIntent(StatisticsIntent.LastDaysClicked(it))
                runCurrent()
            }

            assertThat(repository.requestedRanges)
                .containsExactlyElementsIn(listOf(30, 7, 90, 30).map { StatisticsRange.LastDays(it) })
                .inOrder()
        }

    @Test
    fun `picked dates close the picker and are asked for`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onIntent(StatisticsIntent.CustomClicked)
            assertThat(viewModel.state.value.isPickingDates).isTrue()
            assertThat(viewModel.state.value.today).isEqualTo(today)

            val range = StatisticsRange.Between(today.minus(3, DateTimeUnit.DAY), today)
            viewModel.onIntent(StatisticsIntent.DatesPicked(range))
            runCurrent()

            assertThat(viewModel.state.value.isPickingDates).isFalse()
            assertThat(viewModel.state.value.range).isEqualTo(range)
            assertThat(repository.requestedRanges.last()).isEqualTo(range)
        }

    @Test
    fun `a dismissed picker keeps the range`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onIntent(StatisticsIntent.CustomClicked)

            viewModel.onIntent(StatisticsIntent.DatePickerDismissed)
            runCurrent()

            assertThat(viewModel.state.value.isPickingDates).isFalse()
            assertThat(viewModel.state.value.range).isEqualTo(StatisticsRange.LastDays(30))
            assertThat(repository.requestedRanges).hasSize(1)
        }

    @Test
    fun `a new range keeps the old chart until its data arrives`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            val answer = CompletableDeferred<Outcome<PapersSaved>>()
            repository.onPapersSaved = { answer.await() }

            viewModel.onIntent(StatisticsIntent.LastDaysClicked(7))
            runCurrent()

            assertThat(viewModel.state.value.isLoading).isTrue()
            assertThat(viewModel.state.value.total).isEqualTo(12)
            assertThat(viewModel.state.value.days).containsExactlyElementsIn(data.days)

            answer.complete(Outcome.Success(PapersSaved(total = 0, days = emptyList())))
            runCurrent()

            assertThat(viewModel.state.value.total).isEqualTo(0)
            assertThat(viewModel.state.value.days).isEmpty()
        }

    @Test
    fun `a late answer for an earlier range is ignored`() =
        runTest {
            val week = CompletableDeferred<Outcome<PapersSaved>>()
            val viewModel = viewModel()
            runCurrent()
            repository.onPapersSaved = { range ->
                if (range == StatisticsRange.LastDays(7)) week.await() else Outcome.Success(data)
            }

            viewModel.onIntent(StatisticsIntent.LastDaysClicked(7))
            runCurrent()
            viewModel.onIntent(StatisticsIntent.LastDaysClicked(90))
            runCurrent()
            week.complete(Outcome.Success(PapersSaved(total = 1, days = emptyList())))
            runCurrent()

            assertThat(viewModel.state.value.range).isEqualTo(StatisticsRange.LastDays(90))
            assertThat(viewModel.state.value.total).isEqualTo(12)
        }

    @Test
    fun `tapping the chosen chip does not load again`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(StatisticsIntent.LastDaysClicked(30))
            runCurrent()

            assertThat(repository.requestedRanges).hasSize(1)
        }

    @Test
    fun `a failure keeps the chart and retry loads the same range once`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            repository.onPapersSaved = { Outcome.Failure(AppError.Offline) }
            viewModel.onIntent(StatisticsIntent.LastDaysClicked(7))
            runCurrent()

            assertThat(viewModel.state.value.error).isEqualTo(AppError.Offline)
            assertThat(viewModel.state.value.days).containsExactlyElementsIn(data.days)

            repository.onPapersSaved = { Outcome.Success(data) }
            viewModel.onIntent(StatisticsIntent.RetryClicked)
            viewModel.onIntent(StatisticsIntent.RetryClicked)
            runCurrent()

            assertThat(viewModel.state.value.error).isNull()
            assertThat(repository.requestedRanges)
                .containsExactlyElementsIn(listOf(30, 7, 7).map { StatisticsRange.LastDays(it) })
                .inOrder()
        }

    @Test
    fun `resuming after an answer asks again for the chosen range`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onIntent(StatisticsIntent.LastDaysClicked(7))
            runCurrent()

            viewModel.onIntent(StatisticsIntent.ScreenResumed)
            runCurrent()

            assertThat(repository.requestedRanges)
                .containsExactlyElementsIn(listOf(30, 7, 7).map { StatisticsRange.LastDays(it) })
                .inOrder()
        }

    @Test
    fun `resuming while loading asks once`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(StatisticsIntent.ScreenResumed)
            runCurrent()

            assertThat(repository.requestedRanges).hasSize(1)
        }

    @Test
    fun `old days stay while a resume reloads and when it fails`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            val answer = CompletableDeferred<Outcome<PapersSaved>>()
            repository.onPapersSaved = { answer.await() }

            viewModel.onIntent(StatisticsIntent.ScreenResumed)
            runCurrent()

            assertThat(viewModel.state.value.isLoading).isTrue()
            assertThat(viewModel.state.value.days).containsExactlyElementsIn(data.days)

            answer.complete(Outcome.Failure(AppError.Offline))
            runCurrent()

            assertThat(viewModel.state.value.error).isEqualTo(AppError.Offline)
            assertThat(viewModel.state.value.days).containsExactlyElementsIn(data.days)
        }

    @Test
    fun `a failed first load has no chart`() =
        runTest {
            repository.onPapersSaved = { Outcome.Failure(AppError.ServerFailure) }
            val viewModel = viewModel()
            runCurrent()

            assertThat(viewModel.state.value.days).isNull()
            assertThat(viewModel.state.value.error).isEqualTo(AppError.ServerFailure)
            assertThat(viewModel.state.value.isLoading).isFalse()
        }
}
