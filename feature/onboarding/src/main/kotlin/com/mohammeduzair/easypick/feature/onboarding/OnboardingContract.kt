package com.mohammeduzair.easypick.feature.onboarding

import androidx.compose.runtime.Immutable

/** The defaults are the first frame. */
@Immutable
internal data class OnboardingState(
    val page: Int = 0,
    /** The completion is being stored. The app then replaces this screen. */
    val isFinishing: Boolean = false,
) {
    val isLastPage: Boolean get() = page == OnboardingPage.entries.lastIndex
}

internal sealed interface OnboardingIntent {
    data class PageShown(
        val page: Int,
    ) : OnboardingIntent

    data object NextClicked : OnboardingIntent

    data object SkipClicked : OnboardingIntent

    data object DoneClicked : OnboardingIntent
}

internal sealed interface OnboardingEffect {
    data class ShowPage(
        val page: Int,
    ) : OnboardingEffect
}
