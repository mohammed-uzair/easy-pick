package com.mohammeduzair.easypick.feature.tickets

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class ContentPictureAccessTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val access = ContentPictureAccess(context)

    private fun held() = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }

    @Test
    fun `every grant outside the kept pictures is released`() {
        access.keep(listOf("content://pictures/1", "content://pictures/2"))
        assertThat(held()).containsExactly("content://pictures/1", "content://pictures/2")

        access.releaseAllExcept(listOf("content://pictures/2"))
        assertThat(held()).containsExactly("content://pictures/2")

        access.releaseAllExcept(emptyList())
        assertThat(held()).isEmpty()
    }
}
