package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.AppSettings
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReleaseLockWorkerTest {
    private val fixture = DataFixture()

    @After
    fun close() = fixture.close()

    @Test
    fun `a lock that could not be freed offline is freed when the connection returns`() =
        runTest {
            fixture.givenStored()
            fixture.routes.claim(ROUTE)
            fixture.api.offline = true
            fixture.routes.discard(ROUTE)
            assertThat(fixture.scheduler.releases).containsExactly(WORK_DAY to ROUTE)
            fixture.api.offline = false
            fixture.api.clearCalls()

            assertThat(fixture.releaseWorker().doWork()).isEqualTo(Result.success())

            assertThat(fixture.api.calls.map { it.endpoint }).containsExactly(Endpoint.UNLOCK)
        }

    @Test
    fun `the lock of the discarded day is freed, not one of the current day`() =
        runTest {
            fixture.source.emit(AppSettings(depotCode = "202", salesDate = TODAY.plus(3, DateTimeUnit.DAY)))

            fixture.releaseWorker().doWork()

            val sent = fixture.api.calls.single()
            assertThat(sent.asked()).isEqualTo(Triple(Endpoint.UNLOCK, "101", TODAY.toString()))
            assertThat(sent.routeNumber).isEqualTo(ROUTE)
        }

    @Test
    fun `no connection is retried`() =
        runTest {
            fixture.api.offline = true

            assertThat(fixture.releaseWorker().doWork()).isEqualTo(Result.retry())
        }

    @Test
    fun `a server failure is retried`() =
        runTest {
            fixture.api.refuseNext(Endpoint.UNLOCK, 503)

            assertThat(fixture.releaseWorker().doWork()).isEqualTo(Result.retry())
        }

    @Test
    fun `a refused release is given up`() =
        runTest {
            fixture.api.refuseNext(Endpoint.UNLOCK, 409, ApiErrorCode.ROUTE_LOCKED.name)

            assertThat(fixture.releaseWorker().doWork()).isEqualTo(Result.failure())
        }
}
