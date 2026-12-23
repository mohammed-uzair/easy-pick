package com.mohammeduzair.easypick.feature.onboarding

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val viewModel = OnboardingViewModel(settings)

    @Test
    fun `next asks for the page after the shown one`() =
        runTest {
            viewModel.onIntent(OnboardingIntent.PageShown(1))

            viewModel.effects.test {
                viewModel.onIntent(OnboardingIntent.NextClicked)

                assertThat(awaitItem()).isEqualTo(OnboardingEffect.ShowPage(2))
            }
        }

    @Test
    fun `there is no next page after the last one`() =
        runTest {
            viewModel.onIntent(OnboardingIntent.PageShown(3))

            viewModel.effects.test {
                viewModel.onIntent(OnboardingIntent.NextClicked)

                expectNoEvents()
            }
            assertThat(viewModel.state.value.isLastPage).isTrue()
        }

    @Test
    fun `skip stores the completion`() =
        runTest {
            viewModel.onIntent(OnboardingIntent.SkipClicked)
            runCurrent()

            assertThat(settings.setOnboardingCompletedValues).containsExactly(true)
        }

    @Test
    fun `a double tap on done stores the completion once`() =
        runTest {
            viewModel.onIntent(OnboardingIntent.DoneClicked)
            viewModel.onIntent(OnboardingIntent.DoneClicked)
            runCurrent()

            assertThat(settings.setOnboardingCompletedValues).containsExactly(true)
            assertThat(viewModel.state.value.isFinishing).isTrue()
        }
}
