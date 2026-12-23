package com.mohammeduzair.easypick

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.model.AppSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** What the whole app depends on: the theme and whether onboarding is done. */
@HiltViewModel
internal class MainViewModel
    @Inject
    constructor(
        repository: SettingsRepository,
    ) : ViewModel() {
        /** Null until the settings are read. Eagerly, because the splash screen waits before anything collects. */
        val settings: StateFlow<AppSettings?> =
            repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    }
