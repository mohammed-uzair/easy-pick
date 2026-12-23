package com.mohammeduzair.easypick.feature.onboarding

import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.OnboardingKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object OnboardingNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { _ ->
            entry<OnboardingKey> { OnboardingRoute() }
        }
}
