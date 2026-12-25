package com.mohammeduzair.easypick.core.model

import kotlinx.datetime.LocalDate

data class AppSettings(
    val depotCode: String = "101",
    /** Null means today. */
    val salesDate: LocalDate? = null,
    val routeGroup: ProductGroup? = null,
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val soundsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val analyticsConsent: Boolean = false,
    val routeFilter: ListFilter = ListFilter(),
    val productFilter: ListFilter = ListFilter(),
)

enum class ThemeSetting { SYSTEM, LIGHT, DARK }
