package com.mohammeduzair.easypick.feature.tickets

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.testing.FakeTicketRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class TicketViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeTicketRepository(TicketNumber("T-7"))
    private val savedState = SavedStateHandle()
    private val access = FakePictureAccess()

    private fun TestScope.viewModel(handle: SavedStateHandle = savedState): TicketViewModel {
        val viewModel = TicketViewModel(repository, handle, access)
        viewModel.state.launchIn(backgroundScope)
        runCurrent()
        return viewModel
    }

    private fun TestScope.send(
        viewModel: TicketViewModel,
        text: String = "Broken",
    ) {
        viewModel.onIntent(TicketIntent.DescriptionChanged(text))
        viewModel.onIntent(TicketIntent.SendClicked)
        runCurrent()
    }

    @Test
    fun `blank text is not sent`() =
        runTest {
            val viewModel = viewModel()

            send(viewModel, "   ")

            assertThat(repository.createdTickets).isEmpty()
        }

    @Test
    fun `the chosen type, trimmed text and pictures are sent`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(TicketIntent.TypeSelected(TicketType.CRASH))
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a")))

            send(viewModel, "  It stops \n")

            val sent = repository.createdTickets.single()
            assertThat(sent)
                .isEqualTo(NewTicket(TicketType.CRASH, "It stops", listOf("content://a"), sent.idempotencyKey))
            assertThat(sent.idempotencyKey).isNotEmpty()
        }

    @Test
    fun `text is cut at the limit`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(TicketIntent.DescriptionChanged("a".repeat(MAX_DESCRIPTION_LENGTH + 1)))
            runCurrent()

            assertThat(viewModel.state.value.description).hasLength(MAX_DESCRIPTION_LENGTH)
        }

    @Test
    fun `only the first six pictures are kept and the limit is reported`() =
        runTest {
            val viewModel = viewModel()
            val addresses = List(8) { "content://$it" }

            viewModel.effects.test {
                viewModel.onIntent(TicketIntent.PicturesPicked(addresses.take(4)))
                expectNoEvents()
                viewModel.onIntent(TicketIntent.PicturesPicked(addresses.drop(4)))

                assertThat(awaitItem()).isEqualTo(TicketEffect.PictureLimitReached)
            }
            runCurrent()
            assertThat(viewModel.state.value.pictures).containsExactlyElementsIn(addresses.take(6)).inOrder()
        }

    @Test
    fun `a picture picked twice is attached once and can be removed`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a", "content://b")))
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a")))
            viewModel.onIntent(TicketIntent.PictureRemoved("content://b"))
            runCurrent()

            assertThat(viewModel.state.value.pictures).containsExactly("content://a")
        }

    @Test
    fun `a double tap sends once and the form is locked while sending`() =
        runTest {
            val answer = CompletableDeferred<Outcome<TicketNumber>>()
            repository.onCreate = { answer.await() }
            val viewModel = viewModel()

            send(viewModel)
            viewModel.onIntent(TicketIntent.SendClicked)
            viewModel.onIntent(TicketIntent.DescriptionChanged("Other"))
            viewModel.onIntent(TicketIntent.TypeSelected(TicketType.CRASH))
            runCurrent()

            assertThat(repository.createdTickets).hasSize(1)
            assertThat(viewModel.state.value.isSending).isTrue()
            assertThat(viewModel.state.value.description).isEqualTo("Broken")
            assertThat(viewModel.state.value.type).isEqualTo(TicketType.BUG)
        }

    @Test
    fun `success shows the number and closes once`() =
        runTest {
            val viewModel = viewModel()

            viewModel.effects.test {
                send(viewModel)
                assertThat(viewModel.state.value.ticketNumber).isEqualTo("T-7")
                assertThat(viewModel.state.value.isSending).isFalse()
                expectNoEvents()

                viewModel.onIntent(TicketIntent.SendClicked)
                viewModel.onIntent(TicketIntent.DoneClicked)
                viewModel.onIntent(TicketIntent.DoneClicked)
                runCurrent()

                assertThat(awaitItem()).isEqualTo(TicketEffect.Close)
                expectNoEvents()
            }
            assertThat(repository.createdTickets).hasSize(1)
        }

    @Test
    fun `a failure keeps the input and retry sends it again`() =
        runTest {
            repository.onCreate = { Outcome.Failure(AppError.Offline) }
            val viewModel = viewModel()
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a")))

            send(viewModel)

            assertThat(viewModel.state.value.error).isEqualTo(AppError.Offline)
            assertThat(viewModel.state.value.isSending).isFalse()
            assertThat(viewModel.state.value.description).isEqualTo("Broken")
            assertThat(viewModel.state.value.pictures).containsExactly("content://a")

            repository.onCreate = { Outcome.Success(TicketNumber("T-8")) }
            viewModel.onIntent(TicketIntent.RetryClicked)
            runCurrent()

            assertThat(viewModel.state.value.error).isNull()
            assertThat(viewModel.state.value.ticketNumber).isEqualTo("T-8")
            assertThat(repository.createdTickets).hasSize(2)
            assertThat(repository.createdTickets.last()).isEqualTo(repository.createdTickets.first())
        }

    @Test
    fun `an edit after a failure gives the next send a new key`() =
        runTest {
            repository.onCreate = { Outcome.Failure(AppError.Offline) }
            val viewModel = viewModel()
            send(viewModel)
            val edits =
                listOf(
                    TicketIntent.DescriptionChanged("Still broken"),
                    TicketIntent.TypeSelected(TicketType.CRASH),
                    TicketIntent.PicturesPicked(listOf("content://a")),
                    TicketIntent.PictureRemoved("content://a"),
                )

            edits.forEach {
                viewModel.onIntent(it)
                viewModel.onIntent(TicketIntent.RetryClicked)
                runCurrent()
            }

            val keys = repository.createdTickets.map { it.idempotencyKey }
            assertThat(keys).hasSize(edits.size + 1)
            assertThat(keys).containsNoDuplicates()
        }

    @Test
    fun `the key survives restored state and an edit that changes nothing`() =
        runTest {
            repository.onCreate = { Outcome.Failure(AppError.Offline) }
            send(viewModel())
            val copy = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any?>(it) })
            val restored = viewModel(copy)

            restored.onIntent(TicketIntent.TypeSelected(TicketType.BUG))
            restored.onIntent(TicketIntent.RetryClicked)
            runCurrent()

            assertThat(repository.createdTickets).hasSize(2)
            assertThat(repository.createdTickets.map { it.idempotencyKey }.distinct()).hasSize(1)
        }

    @Test
    fun `access is kept only for the attached pictures`() =
        runTest {
            val viewModel = viewModel()
            val addresses = List(8) { "content://$it" }

            viewModel.onIntent(TicketIntent.PicturesPicked(addresses))
            assertThat(access.held).containsExactlyElementsIn(addresses.take(MAX_PICTURES))

            viewModel.onIntent(TicketIntent.PictureRemoved("content://0"))
            assertThat(access.held).containsExactlyElementsIn(addresses.subList(1, MAX_PICTURES))
        }

    @Test
    fun `access ends once the ticket is sent`() =
        runTest {
            repository.onCreate = { Outcome.Failure(AppError.Offline) }
            val viewModel = viewModel()
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a")))
            send(viewModel)
            assertThat(access.held).containsExactly("content://a")

            repository.onCreate = { Outcome.Success(TicketNumber("T-7")) }
            viewModel.onIntent(TicketIntent.RetryClicked)
            runCurrent()

            assertThat(access.held).isEmpty()
        }

    @Test
    fun `a new form releases what an abandoned one held`() =
        runTest {
            access.keep(listOf("content://old"))

            viewModel()

            assertThat(access.held).isEmpty()
        }

    @Test
    fun `the input is restored from saved state`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(TicketIntent.TypeSelected(TicketType.FEEDBACK))
            viewModel.onIntent(TicketIntent.DescriptionChanged("Nice"))
            viewModel.onIntent(TicketIntent.PicturesPicked(listOf("content://a")))
            val copy = SavedStateHandle(savedState.keys().associateWith { savedState.get<Any?>(it) })

            val restored = TicketViewModel(repository, copy, access)

            // The first frame already has it: the text field takes its text from there.
            assertThat(restored.state.value.type).isEqualTo(TicketType.FEEDBACK)
            assertThat(restored.state.value.description).isEqualTo("Nice")
            assertThat(restored.state.value.pictures).containsExactly("content://a")
        }
}
