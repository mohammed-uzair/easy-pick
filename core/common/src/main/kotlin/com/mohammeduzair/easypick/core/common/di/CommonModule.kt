package com.mohammeduzair.easypick.core.common.di

import com.mohammeduzair.easypick.core.common.ApplicationScope
import com.mohammeduzair.easypick.core.common.DefaultDispatcher
import com.mohammeduzair.easypick.core.common.IoDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Singleton

/** The one place that names the platform dispatchers, everything else gets them injected. */
private class PlatformDispatchers(
    val io: CoroutineDispatcher = Dispatchers.IO,
    val default: CoroutineDispatcher = Dispatchers.Default,
)

@Module
@InstallIn(SingletonComponent::class)
internal object CommonModule {
    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = PlatformDispatchers().io

    @Provides
    @DefaultDispatcher
    fun defaultDispatcher(): CoroutineDispatcher = PlatformDispatchers().default

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)

    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()
}
