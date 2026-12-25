package com.mohammeduzair.easypick.feature.settings

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.WorkDayResult
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ThemeSetting
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import com.mohammeduzair.easypick.core.testing.WorkDayChange
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate(2026, 3, 10)
    private val clock = TestClock(Instant.parse("${today}T00:00:00Z"))
    private val repository = FakeSettingsRepository()

    private fun viewModel() = SettingsViewModel(repository, clock, TEST_ZONE)

    private fun TestScope.send(
        viewModel: SettingsViewModel,
        vararg intents: SettingsIntent,
    ) {
        intents.forEach {
            viewModel.onIntent(it)
            runCurrent()
        }
    }

    @Test
    fun `the screen loads the stored settings`() =
        runTest {
            viewModel().state.test {
                assertThat(awaitItem().isLoading).isTrue()

                val loaded = awaitItem()

                assertThat(loaded.depotCode).isEqualTo("101")
                assertThat(loaded.salesDate).isEqualTo(today)
            }
        }

    @Test
    fun `an entered depot code is stored`() =
        runTest {
            send(viewModel(), SettingsIntent.DepotEntered("202"))

            assertThat(repository.workDayChanges).containsExactly(WorkDayChange("202", null, false))
        }

    @Test
    fun `a depot code typed in Arabic digits is stored as 0 to 9`() =
        runTest {
            val viewModel = viewModel()

            send(viewModel, SettingsIntent.DepotEntered("\u0662\u0660\u0662"))

            assertThat(repository.workDayChanges).containsExactly(WorkDayChange("202", null, false))
        }

    @Test
    fun `an invalid or unchanged depot code is not stored`() =
        runTest {
            val viewModel = viewModel()

            send(
                viewModel,
                SettingsIntent.DepotEntered(""),
                SettingsIntent.DepotEntered("1234567"),
                SettingsIntent.DepotEntered("101"),
            )

            assertThat(repository.workDayChanges).isEmpty()
        }

    @Test
    fun `an allowed date is stored and today is stored as not set`() =
        runTest {
            val viewModel = viewModel()
            send(viewModel, SettingsIntent.SalesDatePicked(today.plus(2, DateTimeUnit.DAY)))
            repository.emit(AppSettings(salesDate = today.plus(2, DateTimeUnit.DAY)))

            send(viewModel, SettingsIntent.SalesDatePicked(today))

            assertThat(repository.workDayChanges)
                .containsExactly(
                    WorkDayChange("101", today.plus(2, DateTimeUnit.DAY), false),
                    WorkDayChange("101", null, false),
                ).inOrder()
        }

    @Test
    fun `a date out of range is not stored`() =
        runTest {
            val viewModel = viewModel()

            send(
                viewModel,
                SettingsIntent.SalesDatePicked(today.plus(3, DateTimeUnit.DAY)),
                SettingsIntent.SalesDatePicked(today.minus(3, DateTimeUnit.DAY)),
            )

            assertThat(repository.workDayChanges).isEmpty()
        }

    @Test
    fun `a stored date that is out of range is dropped with a new depot`() =
        runTest {
            repository.emit(AppSettings(salesDate = today.minus(9, DateTimeUnit.DAY)))

            send(viewModel(), SettingsIntent.DepotEntered("202"))

            assertThat(repository.workDayChanges).containsExactly(WorkDayChange("202", null, false))
        }

    @Test
    fun `unsent picks are asked about and discarded only on confirm`() =
        runTest {
            repository.onSetWorkDay = {
                if (it.discardPicks) WorkDayResult.CHANGED else WorkDayResult.PICKS_WAITING
            }
            val viewModel = viewModel()

            viewModel.state.test {
                runCurrent()
                send(viewModel, SettingsIntent.DepotEntered("202"))
                assertThat(expectMostRecentItem().dialog).isEqualTo(SettingsDialog.DiscardPicks("202", null))
                assertThat(repository.workDayChanges).containsExactly(WorkDayChange("202", null, false))

                send(viewModel, SettingsIntent.DiscardConfirmed)

                assertThat(expectMostRecentItem().dialog).isNull()
                assertThat(repository.workDayChanges.last()).isEqualTo(WorkDayChange("202", null, true))
            }
        }

    @Test
    fun `cancelling keeps the picks and puts the old depot code back`() =
        runTest {
            repository.onSetWorkDay = { WorkDayResult.PICKS_WAITING }
            val viewModel = viewModel()

            viewModel.state.test {
                runCurrent()
                send(viewModel, SettingsIntent.DepotTyped("202"), SettingsIntent.DepotEntered("202"))

                send(viewModel, SettingsIntent.DialogDismissed)

                val state = expectMostRecentItem()
                assertThat(state.dialog).isNull()
                assertThat(state.depotText).isEqualTo("101")
                assertThat(state.depotResets).isEqualTo(1)
                assertThat(repository.workDayChanges).hasSize(1)
            }
        }

    @Test
    fun `a second request while the work day is changing is ignored`() =
        runTest {
            val answer = CompletableDeferred<WorkDayResult>()
            repository.onSetWorkDay = { answer.await() }
            val viewModel = viewModel()

            viewModel.onIntent(SettingsIntent.DepotEntered("202"))
            viewModel.onIntent(SettingsIntent.DepotEntered("202"))
            runCurrent()
            answer.complete(WorkDayResult.CHANGED)
            runCurrent()

            assertThat(repository.workDayChanges).hasSize(1)
        }

    @Test
    fun `every preference is stored at once`() =
        runTest {
            send(
                viewModel(),
                SettingsIntent.RouteGroupSelected(ProductGroup.DAIRY),
                SettingsIntent.ThemeSelected(ThemeSetting.DARK),
                SettingsIntent.SoundsChanged(false),
                SettingsIntent.AnalyticsChanged(true),
            )

            assertThat(repository.setRouteGroups).containsExactly(ProductGroup.DAIRY)
            assertThat(repository.setThemes).containsExactly(ThemeSetting.DARK)
            assertThat(repository.setSoundsEnabledValues).containsExactly(false)
            assertThat(repository.setAnalyticsConsentValues).containsExactly(true)
        }

    @Test
    fun `a selected language is applied and shown`() =
        runTest {
            val viewModel = viewModel()

            viewModel.effects.test {
                viewModel.onIntent(SettingsIntent.LanguageSelected(LanguageOption.ARABIC))

                assertThat(awaitItem()).isEqualTo(SettingsEffect.ApplyLanguage(LanguageOption.ARABIC))
            }
            viewModel.state.test {
                runCurrent()
                assertThat(expectMostRecentItem().language).isEqualTo(LanguageOption.ARABIC)
            }
        }

    @Test
    fun `an about row opens its item`() =
        runTest {
            val viewModel = viewModel()

            viewModel.effects.test {
                viewModel.onIntent(SettingsIntent.AboutClicked(AboutItem.LICENCES))

                assertThat(awaitItem()).isEqualTo(SettingsEffect.Open(AboutItem.LICENCES))
            }
        }
}
