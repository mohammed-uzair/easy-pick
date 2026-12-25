package com.mohammeduzair.easypick.core.datastore

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreTokenDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "installation_token") }
    private var storeJob = Job()

    @After
    fun tearDown() {
        storeJob.cancel()
    }

    /** Closes the open store first, so that what is read afterwards comes from the file. */
    private suspend fun TestScope.open(): TokenDataSource {
        storeJob.cancelAndJoin()
        storeJob = Job()
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + storeJob)
        return DataStoreTokenDataSource(createTokenFileStore(scope) { file })
    }

    @Test
    fun `a new install has no token`() =
        runTest {
            assertThat(open().read()).isNull()
        }

    @Test
    fun `the token survives a new store`() =
        runTest {
            open().write("a-token")

            assertThat(open().read()).isEqualTo("a-token")
        }

    @Test
    fun `a forgotten token stays forgotten`() =
        runTest {
            open().write("a-token")

            open().write(null)

            assertThat(open().read()).isNull()
        }
}
