package com.mohammeduzair.easypick.core.datastore

/** The installation token kept on this device, in a file of its own. */
interface TokenDataSource {
    suspend fun read(): String?

    suspend fun write(token: String?)
}
