package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.database.PendingSubmissionEntity
import com.mohammeduzair.easypick.core.domain.SubmissionState
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SubmissionRecoveryTest {
    private val fixture = DataFixture()
    private val recovery = DefaultSubmissionRecovery(fixture.database, fixture.scheduler)

    @After
    fun close() = fixture.close()

    private suspend fun stored(
        route: Int,
        state: SubmissionState = SubmissionState.PENDING,
    ) = fixture.database.pendingSubmissionDao().upsert(
        PendingSubmissionEntity(route, "101", TODAY, fixture.clock.instant(), state, errorCode = null),
    )

    @Test
    fun `a waiting submission without work is scheduled`() =
        runTest {
            stored(140)
            stored(141)
            fixture.scheduler.working += 141

            recovery.rescheduleLost()

            assertThat(fixture.scheduler.scheduled).containsExactly(140)
        }

    @Test
    fun `a failed submission waits for the picker`() =
        runTest {
            stored(140, SubmissionState.FAILED)

            recovery.rescheduleLost()

            assertThat(fixture.scheduler.scheduled).isEmpty()
        }
}
