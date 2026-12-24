package com.mohammeduzair.easypick.core.analytics.di

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.mixpanel.android.mpmetrics.FeatureFlagOptions
import com.mixpanel.android.mpmetrics.MixpanelAPI
import com.mixpanel.android.mpmetrics.MixpanelOptions
import com.mixpanel.android.mpmetrics.VariantLookupPolicy
import com.mohammeduzair.easypick.core.analytics.AnalyticsConsent
import com.mohammeduzair.easypick.core.analytics.AnalyticsTracker
import com.mohammeduzair.easypick.core.analytics.BuildConfig
import com.mohammeduzair.easypick.core.analytics.CrashReporter
import com.mohammeduzair.easypick.core.analytics.DefaultAnalyticsTracker
import com.mohammeduzair.easypick.core.analytics.DefaultCrashReporter
import com.mohammeduzair.easypick.core.analytics.Experiments
import com.mohammeduzair.easypick.core.analytics.FirebaseBackend
import com.mohammeduzair.easypick.core.analytics.MixpanelBackend
import com.mohammeduzair.easypick.core.analytics.activeBackends
import com.mohammeduzair.easypick.core.common.ApplicationScope
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import java.util.Locale
import javax.inject.Singleton

private const val MIXPANEL_EU_URL = "https://api-eu.mixpanel.com"

@Module
@InstallIn(SingletonComponent::class)
internal object AnalyticsModule {
    @Provides
    @Singleton
    fun defaultTracker(
        @ApplicationContext context: Context,
        consent: AnalyticsConsent,
        @ApplicationScope scope: CoroutineScope,
    ): DefaultAnalyticsTracker {
        val backends =
            activeBackends(
                firebaseConfigured = context.isFirebaseConfigured(),
                mixpanelToken = BuildConfig.MIXPANEL_TOKEN,
                firebase = {
                    FirebaseBackend(FirebaseAnalytics.getInstance(context), FirebaseCrashlytics.getInstance())
                },
                mixpanel = { token -> MixpanelBackend(::installProfile) { createMixpanel(context, token) } },
            )
        return DefaultAnalyticsTracker(backends, consent, scope)
    }

    @Provides
    fun analyticsTracker(tracker: DefaultAnalyticsTracker): AnalyticsTracker = tracker

    @Provides
    fun experiments(tracker: DefaultAnalyticsTracker): Experiments = tracker

    // Takes the tracker because that is what switches crash collection on and off.
    @Provides
    @Singleton
    fun crashReporter(
        @ApplicationContext context: Context,
        tracker: DefaultAnalyticsTracker,
    ): CrashReporter =
        DefaultCrashReporter(
            remote =
                if (context.isFirebaseConfigured()) {
                    FirebaseCrashlytics.getInstance()::recordException
                } else {
                    null
                },
            consentGiven = tracker::consentGiven,
        )

    private fun Context.isFirebaseConfigured() = FirebaseApp.getApps(this).isNotEmpty()

    // The SDK adds the app version, OS version and device model itself.
    private fun installProfile(): Map<String, Any> =
        mapOf(
            "build_type" to BuildConfig.BUILD_TYPE,
            "app_language" to Locale.getDefault().toLanguageTag(),
        )

    // The third argument switches automatic events off.
    private fun createMixpanel(
        context: Context,
        token: String,
    ) = MixpanelAPI.getInstance(context, token, false, mixpanelOptions())

    // Stored variants answer until the server does, so an offline start keeps the same one.
    private fun mixpanelOptions() =
        MixpanelOptions
            .Builder()
            .serverURL(MIXPANEL_EU_URL)
            .featureFlagOptions(
                FeatureFlagOptions
                    .Builder()
                    .enabled(true)
                    .variantLookupPolicy(VariantLookupPolicy.persistenceUntilNetworkSuccess())
                    .build(),
            ).build()
}
