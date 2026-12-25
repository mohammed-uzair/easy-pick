package com.mohammeduzair.easypick.core.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.mohammeduzair.easypick.core.common.IoDispatcher
import com.mohammeduzair.easypick.core.common.suspendRunCatching
import com.mohammeduzair.easypick.core.network.TicketFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val UNKNOWN_NAME = "attachment"

/** Loads the pictures behind the content addresses of a ticket, ready to be uploaded. */
internal class AttachmentReader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        @IoDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        suspend fun read(addresses: List<String>): Result<List<TicketFile>> =
            suspendRunCatching {
                withContext(dispatcher) { addresses.map { context.contentResolver.read(it.toUri()) } }
            }

        private fun ContentResolver.read(uri: Uri): TicketFile {
            val picture = encodePicture(checkNotNull(openInputStream(uri)).use { it.readBytes() })
            val name = displayName(uri) ?: uri.pathSegments.lastOrNull() ?: UNKNOWN_NAME
            return TicketFile(
                name = "${name.substringBeforeLast('.')}.${picture.extension}",
                mimeType = picture.mimeType,
                bytes = picture.bytes,
            )
        }

        private fun ContentResolver.displayName(uri: Uri): String? =
            query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }
