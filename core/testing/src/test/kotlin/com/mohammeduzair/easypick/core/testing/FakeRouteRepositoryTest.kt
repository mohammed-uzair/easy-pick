package com.mohammeduzair.easypick.core.testing

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FakeRouteRepositoryTest {
    @Test
    fun `starts with its routes, records a claim and answers as told`() =
        runTest {
            val route = testRoute()
            val repository = FakeRouteRepository(listOf(route))
            assertThat(repository.routes.first()).containsExactly(route)
            assertThat(repository.route(140).first()).isEqualTo(route)
            repository.onClaim = { Outcome.Failure(AppError.Offline) }

            val outcome = repository.claim(140)

            assertThat(outcome).isEqualTo(Outcome.Failure(AppError.Offline))
            assertThat(repository.claimedNumbers).containsExactly(140)
        }
}
