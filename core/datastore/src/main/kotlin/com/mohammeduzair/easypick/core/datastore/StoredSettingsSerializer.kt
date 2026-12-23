package com.mohammeduzair.easypick.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.InputStream
import java.io.OutputStream

internal object StoredSettingsSerializer : Serializer<StoredSettings> {
    override val defaultValue = StoredSettings()

    override suspend fun readFrom(input: InputStream): StoredSettings =
        try {
            Json.decodeFromString<StoredSettings>(input.readBytes().decodeToString())
        } catch (e: SerializationException) {
            throw CorruptionException("Unreadable settings", e)
        }

    override suspend fun writeTo(
        t: StoredSettings,
        output: OutputStream,
    ) {
        output.write(Json.encodeToString(t).encodeToByteArray())
    }
}

/** Only one store may be open for a file at a time. */
internal fun createSettingsStore(
    scope: CoroutineScope,
    produceFile: () -> File,
): DataStore<StoredSettings> =
    DataStoreFactory.create(
        serializer = StoredSettingsSerializer,
        corruptionHandler =
            ReplaceFileCorruptionHandler { error ->
                Timber.w(error)
                StoredSettings()
            },
        scope = scope,
        produceFile = produceFile,
    )
