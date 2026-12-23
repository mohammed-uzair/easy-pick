package com.mohammeduzair.easypick.feature.onboarding

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class OnboardingViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) : MviViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>() {
        private val shown = MutableStateFlow(OnboardingState())

        override val state: StateFlow<OnboardingState> = shown.asStateFlow()

        override fun onIntent(intent: OnboardingIntent) {
            when (intent) {
                is OnboardingIntent.PageShown -> shown.update { it.copy(page = intent.page) }
                OnboardingIntent.NextClicked -> next()
                OnboardingIntent.SkipClicked, OnboardingIntent.DoneClicked -> finish()
            }
        }

        private fun next() {
            val page = shown.value.page
            if (page < OnboardingPage.entries.lastIndex) sendEffect(OnboardingEffect.ShowPage(page + 1))
        }

        private fun finish() {
            if (shown.value.isFinishing) return
            // Set before launching: a second tap arrives before the coroutine has run.
            shown.update { it.copy(isFinishing = true) }
            viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
        }
    }
