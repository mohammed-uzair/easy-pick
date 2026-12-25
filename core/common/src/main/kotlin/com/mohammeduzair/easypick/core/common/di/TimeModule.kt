package com.mohammeduzair.easypick.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Clock

/**
 * The one place that reads the system time and zone, everything else gets them injected.
 * Public so that the device tests of the app can replace it.
 */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun clock(): Clock = Clock.System

    @Provides
    fun timeZone(): TimeZone = TimeZoneContext.System.currentTimeZone()
}
