package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.database.SavedPaperEntity
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DefaultStatisticsRepositoryTest {
    private val fixture = DataFixture()

    @After
    fun close() = fixture.close()

    private fun day(
        date: String,
        sheets: Long,
    ) = DailyPapersSaved(LocalDate.parse(date), sheets)

    private fun givenServer(vararg days: DailyPapersSaved) {
        // The total of the server covers other days than the range, so it must not be passed on.
        fixture.remoteStatistics.result = Outcome.Success(PapersSaved(total = 9999, days = days.toList()))
    }

    private suspend fun givenLocal(
        date: String,
        route: Int = ROUTE,
    ) = fixture.database.savedPaperDao().upsert(SavedPaperEntity(LocalDate.parse(date), route, sheets = 1))

    private suspend fun saved(range: StatisticsRange) = (fixture.statistics.papersSaved(range) as Outcome.Success).value

    @Test
    fun `local sheets add to the days of the server`() =
        runTest {
            givenServer(day("2026-12-20", 10))
            givenLocal("2026-12-20", route = 140)
            givenLocal("2026-12-20", route = 141)

            assertThat(saved(StatisticsRange.LastDays(7)))
                .isEqualTo(PapersSaved(12, listOf(day("2026-12-20", 12))))
        }

    @Test
    fun `the last 7, 30 and 90 days end on the newest date of the data`() =
        runTest {
            givenServer(
                day("2026-03-12", 1),
                day("2026-03-13", 2),
                day("2026-05-11", 4),
                day("2026-05-12", 8),
                day("2026-06-03", 16),
                day("2026-06-04", 32),
                day("2026-06-10", 64),
            )

            assertThat(saved(StatisticsRange.LastDays(7)).total).isEqualTo(96)
            assertThat(saved(StatisticsRange.LastDays(30)).total).isEqualTo(120)
            assertThat(saved(StatisticsRange.LastDays(90)).total).isEqualTo(126)
        }

    @Test
    fun `a local date can be the newest of the data`() =
        runTest {
            givenServer(day("2026-06-04", 32), day("2026-06-10", 64))
            givenLocal("2026-06-12")

            assertThat(saved(StatisticsRange.LastDays(7)))
                .isEqualTo(PapersSaved(65, listOf(day("2026-06-10", 64), day("2026-06-12", 1))))
        }

    @Test
    fun `a range over the end of a month and a year keeps both ends`() =
        runTest {
            givenServer(day("2025-12-27", 1), day("2025-12-28", 2), day("2026-01-03", 4))

            assertThat(saved(StatisticsRange.LastDays(7)).total).isEqualTo(6)
        }

    @Test
    fun `a custom range keeps its dates and asks the server for them`() =
        runTest {
            givenServer(day("2026-05-31", 1), day("2026-06-01", 2), day("2026-06-03", 4), day("2026-06-04", 8))
            val from = LocalDate.parse("2026-06-01")
            val to = LocalDate.parse("2026-06-03")

            assertThat(saved(StatisticsRange.Between(from, to)).total).isEqualTo(6)
            assertThat(fixture.remoteStatistics.asked).containsExactly(Triple("101", from, to))
        }

    @Test
    fun `the last days ask for the 366 days up to today`() =
        runTest {
            saved(StatisticsRange.LastDays(7))

            assertThat(fixture.remoteStatistics.asked)
                .containsExactly(Triple("101", LocalDate.parse("2025-12-23"), TODAY))
        }

    @Test
    fun `no data at all gives an empty result`() =
        runTest {
            assertThat(saved(StatisticsRange.LastDays(30))).isEqualTo(PapersSaved(0, emptyList()))
        }

    @Test
    fun `a failure of the server is passed on`() =
        runTest {
            fixture.remoteStatistics.result = Outcome.Failure(AppError.Offline)

            assertThat(fixture.statistics.papersSaved(StatisticsRange.LastDays(7)))
                .isEqualTo(Outcome.Failure(AppError.Offline))
        }
}
