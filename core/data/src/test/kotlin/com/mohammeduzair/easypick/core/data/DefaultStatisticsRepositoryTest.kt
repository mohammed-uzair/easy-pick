package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.database.SavedPaperEntity
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.DailyPapersSaved
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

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
        // The server answers all its days and their total, so that total must not be passed on.
        fixture.api.setPapersSaved(days.toList())
    }

    private fun asked() =
        fixture.api.calls.map { call ->
            assertThat(call.endpoint).isEqualTo(Endpoint.PAPERS_SAVED)
            Triple(call.depotCode, call.query["from"], call.query["to"])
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
            assertThat(asked()).containsExactly(Triple("101", from.toString(), to.toString()))
        }

    @Test
    fun `the last days ask for the 366 days up to today`() =
        runTest {
            saved(StatisticsRange.LastDays(7))

            assertThat(asked())
                .containsExactly(Triple("101", "2025-12-23", TODAY.toString()))
        }

    @Test
    fun `no data at all gives an empty result`() =
        runTest {
            givenServer()

            assertThat(saved(StatisticsRange.LastDays(30))).isEqualTo(PapersSaved(0, emptyList()))
        }

    @Test
    fun `a failure of the server is passed on`() =
        runTest {
            fixture.api.offline = true

            assertThat(fixture.statistics.papersSaved(StatisticsRange.LastDays(7)))
                .isEqualTo(Outcome.Failure(AppError.Offline))
            fixture.api.offline = false
        }
}
