package com.mohammeduzair.easypick.core.mvi

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test

class MviViewModelClearTest {
    private class SampleViewModel : MviViewModel<Unit, Unit, Unit>() {
        override val state = MutableStateFlow(Unit)

        override fun onIntent(intent: Unit) = Unit
    }

    @Test
    fun clearingWithoutLeakDetectionInstalledDoesNotFail() {
        val store = ViewModelStore()
        ViewModelProvider.create(store, viewModelFactory { initializer { SampleViewModel() } })[SampleViewModel::class]

        store.clear()
    }
}
