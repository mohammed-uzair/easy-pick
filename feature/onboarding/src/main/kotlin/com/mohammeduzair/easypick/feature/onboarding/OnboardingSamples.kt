package com.mohammeduzair.easypick.feature.onboarding

/** One state per thing the screen can show, for previews and screenshot tests. */
internal object OnboardingSamples {
    val first = OnboardingState()
    val scan = OnboardingState(page = 1)
    val offline = OnboardingState(page = 2)
    val last = OnboardingState(page = 3)
    val finishing = OnboardingState(page = 3, isFinishing = true)
}
