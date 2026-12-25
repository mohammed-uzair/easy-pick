package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.datastore.TokenDataSource
import com.mohammeduzair.easypick.core.network.TokenStore
import javax.inject.Inject

internal class StoredTokenStore
    @Inject
    constructor(
        private val source: TokenDataSource,
    ) : TokenStore {
        override suspend fun read(): String? = source.read()

        override suspend fun write(token: String?) = source.write(token)
    }
