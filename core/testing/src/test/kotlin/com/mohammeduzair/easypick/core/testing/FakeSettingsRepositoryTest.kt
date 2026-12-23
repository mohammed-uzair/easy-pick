package com.mohammeduzair.easypick.core.testing

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeSettingsRepositoryTest {
    @Test
    fun `starts with its settings, records a work day and answers as told`() =
        runTest {
            val start = testAppSettings(depotCode = "210")
            val repository = FakeSettingsRepository(start)
            assertThat(repository.settings.first()).isEqualTo(start)
            repository.onSetWorkDay = { WorkDayResult.PICKS_WAITING }

            val result = repository.setWorkDay("101", salesDate = null)

            assertThat(result).isEqualTo(WorkDayResult.PICKS_WAITING)
            assertThat(repository.workDayChanges)
                .containsExactly(WorkDayChange("101", salesDate = null, discardPicks = false))
        }
}
