package com.mohammeduzair.easypick.core.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject

/** The route a link asked for, until the list of routes takes it. */
@ActivityRetainedScoped
class PendingRouteLink
    @Inject
    constructor() {
        var routeNumber: Int? by mutableStateOf(null)
    }
