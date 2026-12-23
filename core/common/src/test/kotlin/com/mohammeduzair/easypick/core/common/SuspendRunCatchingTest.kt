package com.mohammeduzair.easypick.core.common

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SuspendRunCatchingTest {
    @Test
    fun `the value of the block is a success`() =
        runTest {
            assertThat(suspendRunCatching { 7 }.getOrNull()).isEqualTo(7)
        }

    @Test
    fun `an exception is a failure`() =
        runTest {
            val error = IllegalStateException("broken")

            assertThat(suspendRunCatching { throw error }.exceptionOrNull()).isSameInstanceAs(error)
        }

    @Test
    fun `a cancellation goes through`() =
        runTest {
            var returned = false
            val job =
                launch(start = CoroutineStart.UNDISPATCHED) {
                    suspendRunCatching { awaitCancellation() }
                    returned = true
                }

            job.cancel()
            job.join()

            assertThat(returned).isFalse()
        }
}
