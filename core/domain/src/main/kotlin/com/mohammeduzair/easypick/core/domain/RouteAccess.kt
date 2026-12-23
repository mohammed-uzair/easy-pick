package com.mohammeduzair.easypick.core.domain

import com.mohammeduzair.easypick.core.model.Route
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus

enum class RouteAccess { ALLOWED, ALREADY_SERVED, HELD_BY_OTHER }

/** A partially served route can be opened again. */
fun Route.access(): RouteAccess =
    when {
        status == RouteStatus.SERVED -> RouteAccess.ALREADY_SERVED
        lock == RouteLock.HELD_BY_OTHER -> RouteAccess.HELD_BY_OTHER
        else -> RouteAccess.ALLOWED
    }
