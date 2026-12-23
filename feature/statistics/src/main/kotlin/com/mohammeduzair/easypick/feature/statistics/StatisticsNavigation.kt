package com.mohammeduzair.easypick.feature.statistics

import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object StatisticsNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder = { entry<StatisticsKey> { StatisticsRoute() } }
}
