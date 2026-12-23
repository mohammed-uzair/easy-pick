package com.mohammeduzair.easypick.core.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import com.mohammeduzair.easypick.core.network.TicketFile
import com.mohammeduzair.easypick.core.network.TicketRemoteDataSource
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class DefaultTicketRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fixture = DataFixture()
    private val sent = mutableListOf<TicketFile>()
    private var requests = 0

    private val remote =
        object : TicketRemoteDataSource {
            override suspend fun create(
                ticket: NewTicket,
                files: List<TicketFile>,
            ): Outcome<TicketNumber> {
                requests++
                sent += files
                return Outcome.Success(TicketNumber("TCK-1"))
            }
        }

    private val repository =
        DefaultTicketRepository(remote, AttachmentReader(context, UnconfinedTestDispatcher()), fixture.cached)

    @After
    fun close() = fixture.close()

    private fun ticket(vararg attachments: String) = NewTicket(TicketType.BUG, "Broken", attachments.toList())

    @Test
    fun `the content behind each address is sent with its name`() =
        runTest {
            val file = folder.newFile("shelf.txt").apply { writeText("first") }
            val content = Uri.parse("content://test.attachments/voice-note")
            shadowOf(context.contentResolver).registerInputStream(content, "second".byteInputStream())

            val outcome = repository.create(ticket(Uri.fromFile(file).toString(), content.toString()))

            assertThat(outcome).isEqualTo(Outcome.Success(TicketNumber("TCK-1")))
            assertThat(sent.map { it.name }).containsExactly("shelf.txt", "voice-note").inOrder()
            assertThat(sent.map { it.bytes.decodeToString() }).containsExactly("first", "second").inOrder()
        }

    @Test
    fun `a file that cannot be read fails the ticket and sends nothing`() =
        runTest {
            val missing = Uri.fromFile(folder.root.resolve("gone.txt")).toString()

            val outcome = repository.create(ticket(missing))

            assertThat((outcome as Outcome.Failure).error).isInstanceOf(AppError.Unexpected::class.java)
            assertThat(requests).isEqualTo(0)
        }
}
