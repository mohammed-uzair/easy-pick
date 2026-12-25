package com.mohammeduzair.easypick.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import kotlinx.coroutines.CoroutineScope
import java.io.File
import java.io.InputStream
import java.io.OutputStream

internal data class StoredToken(
    val value: String?,
) {
    override fun toString() = "StoredToken"
}

/** The file holds the token as plain text. Nothing is parsed, so no error can quote it. */
internal object StoredTokenSerializer : Serializer<StoredToken> {
    override val defaultValue = StoredToken(null)

    override suspend fun readFrom(input: InputStream) =
        StoredToken(input.readBytes().decodeToString().ifEmpty { null })

    override suspend fun writeTo(
        t: StoredToken,
        output: OutputStream,
    ) {
        output.write(t.value.orEmpty().encodeToByteArray())
    }
}

/** Only one store may be open for a file at a time. */
internal fun createTokenFileStore(
    scope: CoroutineScope,
    produceFile: () -> File,
): DataStore<StoredToken> =
    DataStoreFactory.create(serializer = StoredTokenSerializer, scope = scope, produceFile = produceFile)
