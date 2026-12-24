package com.mohammeduzair.easypick.core.mvi

import androidx.annotation.CallSuper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

/** One state out, intents in, and effects for the few things that happen once. */
abstract class MviViewModel<S : Any, I : Any, E : Any> : ViewModel() {
    abstract val state: StateFlow<S>

    private val effectChannel = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = effectChannel.receiveAsFlow()

    abstract fun onIntent(intent: I)

    protected fun sendEffect(effect: E) {
        effectChannel.trySend(effect)
    }

    @CallSuper
    override fun onCleared() {
        watchCleared()
    }

    /** Keeps the source alive for 5 seconds without a collector, so a rotation doesn't restart it. */
    protected fun Flow<S>.asState(initial: S): StateFlow<S> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initial)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
