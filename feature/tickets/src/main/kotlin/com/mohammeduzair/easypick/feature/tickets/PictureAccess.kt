package com.mohammeduzair.easypick.feature.tickets

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Lasting read access to attached pictures: the picker's grant ends with the process, the draft doesn't. */
internal interface PictureAccess {
    fun keep(addresses: List<String>)

    /** Gives up every lasting grant the app holds for anything else. */
    fun releaseAllExcept(addresses: List<String>)
}

internal class ContentPictureAccess
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : PictureAccess {
        private val resolver get() = context.contentResolver

        override fun keep(addresses: List<String>) {
            // Not every picker offers a lasting grant. The picture can still be sent while the app stays alive.
            addresses.forEach { runCatching { resolver.takePersistableUriPermission(it.toUri(), READ) } }
        }

        override fun releaseAllExcept(addresses: List<String>) {
            val wanted = addresses.map { it.toUri() }.toSet()
            resolver.persistedUriPermissions
                .map { it.uri }
                .filterNot { it in wanted }
                .forEach(::release)
        }

        private fun release(uri: Uri) {
            // The system may have dropped the grant since it was listed.
            runCatching { resolver.releasePersistableUriPermission(uri, READ) }
        }

        private companion object {
            const val READ = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
    }

@Module
@InstallIn(ViewModelComponent::class)
internal interface PictureAccessModule {
    @Binds
    fun pictureAccess(access: ContentPictureAccess): PictureAccess
}
