package com.mohammeduzair.easypick.core.network

/** Keeps the token that tells the server which installation asks. It must never be logged. */
interface TokenStore {
    suspend fun read(): String?

    /** A null token forgets the stored one. */
    suspend fun write(token: String?)
}
