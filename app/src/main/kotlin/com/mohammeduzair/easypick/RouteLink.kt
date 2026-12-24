package com.mohammeduzair.easypick

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Only matched against a link, never on a back stack. */
@Serializable
internal data class RouteLink(
    val routeNumber: Int,
) : NavKey
