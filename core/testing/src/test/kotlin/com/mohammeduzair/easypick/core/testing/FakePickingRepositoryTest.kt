package com.mohammeduzair.easypick.core.testing

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakePickingRepositoryTest {
    @Test
    fun `starts with its products, records a submit and answers as told`() =
        runTest {
            val product = testProduct()
            val repository = FakePickingRepository(mapOf(140 to listOf(product)))
            assertThat(repository.products(140).first()).containsExactly(product)
            assertThat(repository.products(141).first()).isEmpty()
            assertThat(repository.pendingSubmissions.first()).isEmpty()
            repository.onSubmit = { Outcome.Failure(AppError.Timeout) }

            val outcome = repository.submit(140)

            assertThat(outcome).isEqualTo(Outcome.Failure(AppError.Timeout))
            assertThat(repository.submittedRoutes).containsExactly(140)
        }
}
