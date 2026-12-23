package com.mohammeduzair.easypick.core.datastore

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import timber.log.Timber
import java.io.File
import java.time.LocalDate

class DataStoreSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.json") }
    private var storeJob = Job()

    @After
    fun tearDown() {
        storeJob.cancel()
        Timber.uprootAll()
    }

    /** Closes the open store first, so that what is read afterwards comes from the file. */
    private suspend fun TestScope.open(): SettingsDataSource {
        storeJob.cancelAndJoin()
        storeJob = Job()
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + storeJob)
        return DataStoreSettingsDataSource(createSettingsStore(scope) { file })
    }

    private suspend fun TestScope.reopened(): AppSettings = open().settings.first()

    @Test
    fun `a new install has the default settings`() =
        runTest {
            assertThat(reopened())
                .isEqualTo(
                    AppSettings(
                        depotCode = "101",
                        salesDate = null,
                        routeGroup = null,
                        theme = ThemeSetting.SYSTEM,
                        soundsEnabled = true,
                        onboardingCompleted = false,
                        analyticsConsent = false,
                        routeFilter = ListFilter(),
                        productFilter = ListFilter(),
                    ),
                )
        }

    @Test
    fun `the settings flow emits each change`() =
        runTest {
            val source = open()

            source.settings.test {
                assertThat(awaitItem()).isEqualTo(AppSettings())
                source.setTheme(ThemeSetting.DARK)
                assertThat(awaitItem()).isEqualTo(AppSettings(theme = ThemeSetting.DARK))
            }
        }

    @Test
    fun `the depot and sales date are kept`() =
        runTest {
            open().setWorkDay("7", LocalDate.of(2026, 3, 5))

            assertThat(reopened()).isEqualTo(AppSettings(depotCode = "7", salesDate = LocalDate.of(2026, 3, 5)))
        }

    @Test
    fun `a cleared sales date means today again`() =
        runTest {
            val source = open()
            source.setWorkDay("101", LocalDate.of(2026, 3, 5))

            source.setWorkDay("101", null)

            assertThat(reopened().salesDate).isNull()
        }

    @Test
    fun `a sales date of every month round trips as ISO text`() =
        runTest {
            (1..12).forEach { month ->
                val date = LocalDate.of(2026, month, 28)

                open().setWorkDay("101", date)

                assertThat(file.readText()).contains("\"$date\"")
                assertThat(reopened().salesDate).isEqualTo(date)
            }
        }

    @Test
    fun `the route group is kept and can be cleared`() =
        runTest {
            open().setRouteGroup(ProductGroup.NON_IPNC)
            assertThat(reopened()).isEqualTo(AppSettings(routeGroup = ProductGroup.NON_IPNC))

            open().setRouteGroup(null)
            assertThat(reopened()).isEqualTo(AppSettings())
        }

    @Test
    fun `the theme is kept`() =
        runTest {
            open().setTheme(ThemeSetting.LIGHT)

            assertThat(reopened()).isEqualTo(AppSettings(theme = ThemeSetting.LIGHT))
        }

    @Test
    fun `turning sounds off is kept`() =
        runTest {
            open().setSoundsEnabled(false)

            assertThat(reopened()).isEqualTo(AppSettings(soundsEnabled = false))
        }

    @Test
    fun `completed onboarding is kept`() =
        runTest {
            open().setOnboardingCompleted(true)

            assertThat(reopened()).isEqualTo(AppSettings(onboardingCompleted = true))
        }

    @Test
    fun `analytics consent is kept`() =
        runTest {
            open().setAnalyticsConsent(true)

            assertThat(reopened()).isEqualTo(AppSettings(analyticsConsent = true))
        }

    @Test
    fun `the route filter is kept apart from the product filter`() =
        runTest {
            open().setRouteFilter(FILTER)

            assertThat(reopened()).isEqualTo(AppSettings(routeFilter = FILTER))
        }

    @Test
    fun `the product filter is kept apart from the route filter`() =
        runTest {
            open().setProductFilter(FILTER)

            assertThat(reopened()).isEqualTo(AppSettings(productFilter = FILTER))
        }

    @Test
    fun `a corrupted file falls back to the defaults and is logged`() =
        runTest {
            val logged = mutableListOf<Throwable?>()
            Timber.plant(recordingTree(logged))
            file.writeText("not json {")

            assertThat(reopened()).isEqualTo(AppSettings())
            assertThat(logged).hasSize(1)
        }

    @Test
    fun `an unreadable sales date falls back to the defaults`() =
        runTest {
            file.writeText("""{"depotCode":"7","salesDate":"05/03/2026"}""")

            assertThat(reopened()).isEqualTo(AppSettings())
        }

    @Test
    fun `settings can be changed again after a corrupted file`() =
        runTest {
            file.writeText("not json {")

            open().setSoundsEnabled(false)

            assertThat(reopened()).isEqualTo(AppSettings(soundsEnabled = false))
        }

    private fun recordingTree(logged: MutableList<Throwable?>) =
        object : Timber.Tree() {
            override fun log(
                priority: Int,
                tag: String?,
                message: String,
                t: Throwable?,
            ) {
                logged.add(t)
            }
        }

    private companion object {
        val FILTER =
            ListFilter(
                sortField = SortField.Status,
                descending = true,
                categories = setOf(Category.Dairy, Category.Bakery),
                types = setOf(ProductType.NonIPNC),
                customerOnly = true,
            )
    }
}
