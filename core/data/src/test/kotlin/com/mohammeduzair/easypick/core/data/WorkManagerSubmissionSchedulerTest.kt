package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkManagerSubmissionSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun start() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
    }

    private val workManager get() = WorkManager.getInstance(context)

    private fun work() = workManager.getWorkInfosForUniqueWork("submit-picks-140").get()

    @Test
    fun `a submission waits for a connection under the name of its route`() {
        WorkManagerSubmissionScheduler(workManager).schedule(140)

        val info = work().single()
        assertThat(info.state).isEqualTo(WorkInfo.State.ENQUEUED)
        assertThat(info.constraints.requiredNetworkType).isEqualTo(NetworkType.CONNECTED)
    }

    @Test
    fun `scheduling again replaces the work and cancel stops it`() {
        val scheduler = WorkManagerSubmissionScheduler(workManager)
        scheduler.schedule(140)
        val first = work().single().id

        scheduler.schedule(140)
        assertThat(work().single().id).isNotEqualTo(first)

        scheduler.cancel(140)
        assertThat(work().single().state).isEqualTo(WorkInfo.State.CANCELLED)
    }

    @Test
    fun `work counts as scheduled only until it is finished or cancelled`() =
        runTest {
            val scheduler = WorkManagerSubmissionScheduler(workManager)
            assertThat(scheduler.isScheduled(140)).isFalse()

            scheduler.schedule(140)
            assertThat(scheduler.isScheduled(140)).isTrue()

            scheduler.cancel(140)
            assertThat(scheduler.isScheduled(140)).isFalse()
        }

    @Test
    fun `a release waits for a connection until it is cancelled`() =
        runTest {
            val scheduler = WorkManagerSubmissionScheduler(workManager)

            scheduler.scheduleRelease(WORK_DAY, 140)

            val info = workManager.getWorkInfosForUniqueWork("release-lock-101-$TODAY-140").get().single()
            assertThat(info.constraints.requiredNetworkType).isEqualTo(NetworkType.CONNECTED)
            assertThat(scheduler.isReleaseScheduled(WORK_DAY, 140)).isTrue()
            assertThat(scheduler.isScheduled(140)).isFalse()

            scheduler.cancelRelease(WORK_DAY, 140)
            assertThat(scheduler.isReleaseScheduled(WORK_DAY, 140)).isFalse()
        }
}
