package com.mohammeduzair.easypick

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.analytics.CrashReporter
import com.mohammeduzair.easypick.core.common.ApplicationScope
import com.mohammeduzair.easypick.core.data.SubmissionRecovery
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class EasyPickApplication :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    // Creating these applies the stored consent choice to the services, on every launch.
    @Inject lateinit var analyticsTracker: AnalyticsTracker

    @Inject lateinit var crashReporter: CrashReporter

    // Lazy: it needs WorkManager, which is configured with the factory above and so comes after injection.
    @Inject lateinit var submissionRecovery: Lazy<SubmissionRecovery>

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        applicationScope.launch { submissionRecovery.get().rescheduleLost() }
    }
}
