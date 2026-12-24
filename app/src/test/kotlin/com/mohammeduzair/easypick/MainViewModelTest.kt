package com.mohammeduzair.easypick

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.navigation.PendingRouteLink
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

private const val LINK = "easypick://statistics"

class MainViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val savedState = SavedStateHandle()

    private val pendingRoute = PendingRouteLink()

    private fun viewModel() = MainViewModel(FakeSettingsRepository(), savedState, pendingRoute)

    @Test
    fun `a link waits until it is consumed`() {
        val viewModel = viewModel()
        assertThat(viewModel.pendingLink.value).isNull()

        viewModel.openLink(LINK)
        assertThat(viewModel.pendingLink.value).isEqualTo(LINK)

        viewModel.consumeLink(routeNumber = null)
        assertThat(viewModel.pendingLink.value).isNull()
        assertThat(pendingRoute.routeNumber).isNull()
    }

    @Test
    fun `the route of a consumed link goes on to the list of routes`() {
        val viewModel = viewModel()
        viewModel.openLink("easypick://routes/129")

        viewModel.consumeLink(routeNumber = 129)

        assertThat(pendingRoute.routeNumber).isEqualTo(129)
        assertThat(viewModel.pendingLink.value).isNull()
    }

    @Test
    fun `a waiting link is restored with the saved state`() {
        viewModel().openLink(LINK)

        assertThat(viewModel().pendingLink.value).isEqualTo(LINK)
    }
}
