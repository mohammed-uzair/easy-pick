package com.mohammeduzair.easypick.core.testing

import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.StatisticsRepository
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [StatisticsRepository]. Every range answers with the same data. Set [onPapersSaved] to fail a
 * call, to suspend it until the test lets it answer, or to answer by range.
 */
class FakeStatisticsRepository(
    initial: PapersSaved = PapersSaved(total = 0, days = emptyList()),
) : StatisticsRepository {
    private val stored = MutableStateFlow(initial)

    var onPapersSaved: suspend (StatisticsRange) -> Outcome<PapersSaved> = { Outcome.Success(stored.value) }

    private val requested = mutableListOf<StatisticsRange>()
    val requestedRanges: List<StatisticsRange> get() = requested

    fun emit(papersSaved: PapersSaved) {
        stored.value = papersSaved
    }

    override suspend fun papersSaved(range: StatisticsRange): Outcome<PapersSaved> {
        requested += range
        return onPapersSaved(range)
    }
}
