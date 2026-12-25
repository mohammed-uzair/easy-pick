package com.mohammeduzair.easypick.core.datastore

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.first
import javax.inject.Inject

internal class DataStoreTokenDataSource
    @Inject
    constructor(
        private val store: DataStore<StoredToken>,
    ) : TokenDataSource {
        override suspend fun read(): String? = store.data.first().value

        override suspend fun write(token: String?) {
            store.updateData { StoredToken(token) }
        }
    }
