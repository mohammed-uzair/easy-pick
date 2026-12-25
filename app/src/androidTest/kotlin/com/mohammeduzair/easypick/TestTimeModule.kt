package com.mohammeduzair.easypick

import com.mohammeduzair.easypick.core.common.di.TimeModule
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.datetime.TimeZone
import javax.inject.Singleton
import kotlin.time.Clock

/** Stops the app's time, so the journeys see the same day as the data of the mock API. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [TimeModule::class])
internal object TestTimeModule {
    @Provides
    @Singleton
    fun testClock(): TestClock = TestClock()

    @Provides
    fun clock(testClock: TestClock): Clock = testClock

    @Provides
    fun timeZone(): TimeZone = TEST_ZONE
}
