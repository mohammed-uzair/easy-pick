package com.mohammeduzair.easypick

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import com.mohammeduzair.easypick.core.testing.MainDispatcherRule
import org.junit.Rule
import org.junit.Test

private const val LINK = "easypick://statistics"

class MainViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val savedState = SavedStateHandle()

    private fun viewModel() = MainViewModel(FakeSettingsRepository(), savedState)

    @Test
    fun `a link waits until it is consumed`() {
        val viewModel = viewModel()
        assertThat(viewModel.pendingLink.value).isNull()

        viewModel.openLink(LINK)
        assertThat(viewModel.pendingLink.value).isEqualTo(LINK)

        viewModel.consumeLink()
        assertThat(viewModel.pendingLink.value).isNull()
    }

    @Test
    fun `a waiting link is restored with the saved state`() {
        viewModel().openLink(LINK)

        assertThat(viewModel().pendingLink.value).isEqualTo(LINK)
    }
}
