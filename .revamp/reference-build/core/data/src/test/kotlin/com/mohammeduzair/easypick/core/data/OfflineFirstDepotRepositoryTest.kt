package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.model.SelectionState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineFirstDepotRepositoryTest {
    private val database = inMemoryDatabase()
    private val remote = FakeDepotRemoteDataSource()
    private val scheduler = RecordingScheduler()
    private val repository =
        OfflineFirstDepotRepository(database.depotDao(), database.depotSelectionDao(), remote, scheduler)

    private val north = Depot("101", "North Gate")
    private val harbour = Depot("210", "Harbour")

    @After
    fun close() = database.close()

    @Test
    fun `list is empty first and then shows what a refresh stored`() =
        runTest {
            remote.depotsResult = Outcome.Success(listOf(north, harbour))

            repository.depots.test {
                assertThat(awaitItem()).isEmpty()
                assertThat(repository.refresh()).isEqualTo(Outcome.Success(Unit))
                assertThat(awaitItem()).containsExactly(north, harbour).inOrder()
            }
        }

    @Test
    fun `selection is saved and scheduled without the server`() =
        runTest {
            givenStored(north)

            assertThat(repository.select("101")).isEqualTo(Outcome.Success(Unit))

            assertThat(
                repository.depots
                    .first()
                    .single()
                    .selection,
            ).isEqualTo(SelectionState.PENDING)
            assertThat(scheduler.scheduled).containsExactly("101")
            assertThat(remote.selected).isEmpty()
        }

    @Test
    fun `refresh keeps the local selection`() =
        runTest {
            givenStored(north)
            repository.select("101")

            remote.depotsResult = Outcome.Success(listOf(north.copy(name = "North Gate 2"), harbour))
            repository.refresh()

            assertThat(repository.depots.first())
                .containsExactly(Depot("101", "North Gate 2", SelectionState.PENDING), harbour)
                .inOrder()
        }

    @Test
    fun `failed refresh keeps the list and reports the error`() =
        runTest {
            givenStored(north, harbour)
            remote.depotsResult = Outcome.Failure(AppError.Offline)

            assertThat(repository.refresh()).isEqualTo(Outcome.Failure(AppError.Offline))

            assertThat(repository.depots.first()).containsExactly(north, harbour).inOrder()
        }

    private suspend fun givenStored(vararg depots: Depot) {
        remote.depotsResult = Outcome.Success(depots.toList())
        repository.refresh()
    }
}
