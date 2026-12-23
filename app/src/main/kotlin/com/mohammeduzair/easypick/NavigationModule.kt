package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(ActivityRetainedComponent::class)
internal interface NavigationModule {
    // Declares the set, so the app also builds while no feature adds an entry.
    @Multibinds
    fun entryBuilders(): Set<@JvmSuppressWildcards EntryBuilder>
}
