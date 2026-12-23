package com.mohammeduzair.easypick.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingKey : NavKey

@Serializable
data object HomeKey : NavKey

@Serializable
data object RoutesKey : NavKey

@Serializable
data class ProductsKey(
    val routeNumber: Int,
) : NavKey

@Serializable
data class PickKey(
    val routeNumber: Int,
    val productNumber: Int,
) : NavKey

@Serializable
data object StatisticsKey : NavKey

@Serializable
data object SettingsKey : NavKey

@Serializable
data object ComponentCatalogueKey : NavKey

@Serializable
data object LicencesKey : NavKey

@Serializable
data object TicketKey : NavKey

@Serializable
data class ScannerKey(
    val purpose: ScanPurpose,
) : NavKey

/** What the scanner is looking for. */
@Serializable
enum class ScanPurpose {
    ROUTE,
    PRODUCT,
}

/** The key under which the scanner puts its text on the result bus. */
val ScanPurpose.resultKey: String
    get() = "scan_result_$name"
