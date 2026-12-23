package com.mohammeduzair.easypick.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DepotsKey : NavKey

@Serializable
data class DepotKey(
    val code: String,
) : NavKey

/** Shown as a bottom sheet over the depot it belongs to. */
@Serializable
data class DepotActionsKey(
    val code: String,
) : NavKey
