package com.mohammeduzair.easypick

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.navigation.PendingRouteLink
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

private const val KEY_LINK = "deep_link"

/** What the whole app depends on: the theme, whether onboarding is done and a link that waits to be opened. */
@HiltViewModel
internal class MainViewModel
    @Inject
    constructor(
        repository: SettingsRepository,
        private val savedState: SavedStateHandle,
        private val pendingRoute: PendingRouteLink,
    ) : ViewModel() {
        /** Null until the settings are read. Eagerly, because the splash screen waits before anything collects. */
        val settings: StateFlow<AppSettings?> =
            repository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        /** Saved, so that it outlasts onboarding and a new process. */
        val pendingLink: StateFlow<String?> = savedState.getStateFlow<String?>(KEY_LINK, null)

        fun openLink(uri: String) {
            savedState[KEY_LINK] = uri
        }

        /** Called once the screen of the link shows. A [routeNumber] goes on to the list of routes. */
        fun consumeLink(routeNumber: Int?) {
            if (routeNumber != null) pendingRoute.routeNumber = routeNumber
            savedState[KEY_LINK] = null
        }
    }
