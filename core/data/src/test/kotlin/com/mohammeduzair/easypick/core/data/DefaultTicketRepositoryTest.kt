package com.mohammeduzair.easypick.core.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.mockapi.ApiCall
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.NewTicket
import com.mohammeduzair.easypick.core.model.TicketNumber
import com.mohammeduzair.easypick.core.model.TicketType
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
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

    private val repository =
        DefaultTicketRepository(
            fixture.remote.tickets,
            AttachmentReader(context, UnconfinedTestDispatcher()),
            fixture.cached,
        )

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

            assertThat(outcome).isEqualTo(Outcome.Success(TicketNumber("TCK-20261223-0001")))
            val request = fixture.api.calls.single()
            assertThat(request.endpoint).isEqualTo(Endpoint.TICKET)
            val (ticketParts, fileParts) = request.parts().partition { "name=\"ticket\"" in it.first }
            val text = JSONObject(ticketParts.single().second)
            assertThat(text.getString("type")).isEqualTo("BUG")
            assertThat(text.getString("description")).isEqualTo("Broken")
            assertThat(fileParts.map { it.first.substringAfter("filename=\"").substringBefore('"') })
                .containsExactly("shelf.txt", "voice-note")
                .inOrder()
            assertThat(fileParts.map { it.second }).containsExactly("first", "second").inOrder()
        }

    @Test
    fun `a file that cannot be read fails the ticket and sends nothing`() =
        runTest {
            val missing = Uri.fromFile(folder.root.resolve("gone.txt")).toString()

            val outcome = repository.create(ticket(missing))

            assertThat((outcome as Outcome.Failure).error).isInstanceOf(AppError.Unexpected::class.java)
            assertThat(fixture.api.calls).isEmpty()
        }

    /** The headers and the content of each part of a multipart body. */
    private fun ApiCall.parts(): List<Pair<String, String>> {
        val boundary = checkNotNull(headers["Content-Type"]).substringAfter("boundary=")
        // Before the first boundary there is nothing, after the last one only the closing dashes.
        return body.split("--$boundary").drop(1).dropLast(1).map {
            val part = it.removeSurrounding("\r\n")
            part.substringBefore("\r\n\r\n") to part.substringAfter("\r\n\r\n")
        }
    }
}
