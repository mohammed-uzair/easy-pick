package com.mohammeduzair.easypick.core.testing

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.PapersSaved
import com.mohammeduzair.easypick.core.model.StatisticsRange
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeStatisticsRepositoryTest {
    @Test
    fun `answers with its start value until told otherwise and records the range`() =
        runTest {
            val start = PapersSaved(total = 3, days = emptyList())
            val repository = FakeStatisticsRepository(start)
            val range = StatisticsRange.LastDays(7)

            assertThat(repository.papersSaved(range)).isEqualTo(Outcome.Success(start))
            repository.onPapersSaved = { Outcome.Failure(AppError.ServerFailure) }
            assertThat(repository.papersSaved(range)).isEqualTo(Outcome.Failure(AppError.ServerFailure))

            assertThat(repository.requestedRanges).containsExactly(range, range)
        }
}
