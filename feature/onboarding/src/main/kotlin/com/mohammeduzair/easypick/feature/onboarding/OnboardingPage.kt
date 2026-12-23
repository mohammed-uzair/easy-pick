package com.mohammeduzair.easypick.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

internal enum class OnboardingPage(
    @param:DrawableRes val image: Int,
    @param:StringRes val title: Int,
    @param:StringRes val message: Int,
) {
    ROUTES(R.drawable.ill_routes, R.string.onboarding_routes_title, R.string.onboarding_routes_message),
    SCAN(R.drawable.ill_scan, R.string.onboarding_scan_title, R.string.onboarding_scan_message),
    OFFLINE(R.drawable.ill_offline, R.string.onboarding_offline_title, R.string.onboarding_offline_message),
    PAPER(R.drawable.ill_paper, R.string.onboarding_paper_title, R.string.onboarding_paper_message),
}
