package com.mohammeduzair.easypick.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.mockapi.Endpoint
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.testing.testRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DefaultSettingsRepositoryTest {
    private val fixture = DataFixture()
    private val repository = fixture.settingsRepository

    @After
    fun close() = fixture.close()

    private suspend fun settings() = repository.settings.first()

    private suspend fun storedRoutes() = fixture.routes.routes.first()

    private suspend fun givenPick() {
        fixture.givenStored()
        fixture.picking.savePick(ROUTE, 1001, Quantity(1, 0))
    }

    @Test
    fun `the same work day clears nothing, also when today is named`() =
        runTest {
            givenPick()

            assertThat(repository.setWorkDay("101", TODAY)).isEqualTo(WorkDayResult.CHANGED)

            assertThat(settings().salesDate).isEqualTo(TODAY)
            assertThat(storedRoutes()).hasSize(1)
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `waiting picks keep the work day unless they may be discarded`() =
        runTest {
            givenPick()

            assertThat(repository.setWorkDay("202", null)).isEqualTo(WorkDayResult.PICKS_WAITING)

            assertThat(settings().depotCode).isEqualTo("101")
            assertThat(storedRoutes()).hasSize(1)
            assertThat(fixture.api.calls).isEmpty()
        }

    @Test
    fun `a failed submission counts as waiting picks`() =
        runTest {
            givenPick()
            fixture.picking.submit(ROUTE)
            fixture.api.answerNext(Endpoint.SUBMIT, 200, "not json")
            fixture.worker().doWork()
            fixture.database.pickDao().deleteAll()

            assertThat(repository.setWorkDay("202", null)).isEqualTo(WorkDayResult.PICKS_WAITING)
        }

    @Test
    fun `discarding cancels the work, frees the old locks, then clears all but saved papers`() =
        runTest {
            fixture.givenStored()
            fixture.routes.claim(ROUTE)
            fixture.picking.savePick(ROUTE, 1001, Quantity(1, 0))
            fixture.picking.submit(ROUTE)
            fixture.worker().doWork()
            fixture.routes.claim(ROUTE)
            fixture.picking.savePick(ROUTE, 1002, Quantity(1, 0))
            // Refused and not offline: a call without a connection would not be recorded.
            fixture.api.refuseNext(Endpoint.UNLOCK, 503)
            fixture.api.clearCalls()
            fixture.scheduler.onCancel = {
                assertThat(fixture.api.calls.map { it.endpoint }).doesNotContain(Endpoint.UNLOCK)
            }

            assertThat(repository.setWorkDay("202", TODAY.plus(1, DateTimeUnit.DAY), discardPicks = true))
                .isEqualTo(WorkDayResult.CHANGED)

            assertThat(fixture.scheduler.cancelled).containsExactly(ROUTE)
            val unlock = fixture.api.calls.single()
            assertThat(unlock.asked()).isEqualTo(Triple(Endpoint.UNLOCK, "101", TODAY.toString()))
            assertThat(unlock.routeNumber).isEqualTo(ROUTE)
            assertThat(storedRoutes()).isEmpty()
            assertThat(fixture.database.pickDao().forRoute(ROUTE)).isEmpty()
            assertThat(fixture.database.submittedPickDao().forRoute(ROUTE)).isEmpty()
            assertThat(fixture.database.routeOverrideDao().find(ROUTE)).isNull()
            assertThat(fixture.database.savedPaperDao().all()).hasSize(1)
            assertThat(settings().depotCode).isEqualTo("202")
        }

    @Test
    fun `the next call after a change is made for the new work day`() =
        runTest {
            fixture.api.depots = setOf("101", "202")
            fixture.givenStored(testRoute(ROUTE))

            repository.setWorkDay("202", TODAY.plus(1, DateTimeUnit.DAY))
            fixture.routes.refreshRoutes()

            assertThat(
                fixture.api.calls
                    .last()
                    .asked(),
            ).isEqualTo(Triple(Endpoint.ROUTES, "202", TODAY.plus(1, DateTimeUnit.DAY).toString()))
        }

    @Test
    fun `each setter changes its own setting`() =
        runTest {
            repository.settings.test {
                assertThat(awaitItem()).isEqualTo(AppSettings())
                repository.setRouteGroup(ProductGroup.DAIRY)
                repository.setTheme(ThemeSetting.DARK)
                repository.setSoundsEnabled(false)
                repository.setOnboardingCompleted(true)
                repository.setAnalyticsConsent(true)

                assertThat(expectMostRecentItem())
                    .isEqualTo(
                        AppSettings(
                            routeGroup = ProductGroup.DAIRY,
                            theme = ThemeSetting.DARK,
                            soundsEnabled = false,
                            onboardingCompleted = true,
                            analyticsConsent = true,
                        ),
                    )
            }
        }

    @Test
    fun `consent follows the setting`() =
        runTest {
            fixture.cached.granted.test {
                assertThat(awaitItem()).isFalse()
                repository.setAnalyticsConsent(true)
                assertThat(awaitItem()).isTrue()
                repository.setTheme(ThemeSetting.DARK)
                repository.setAnalyticsConsent(false)
                assertThat(awaitItem()).isFalse()
            }
        }
}
