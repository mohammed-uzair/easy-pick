package com.mohammeduzair.easypick

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.mohammeduzair.easypick.core.mockapi.MockApi
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.components.SingletonComponent
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface JourneyEntryPoint {
    fun server(): MockApi

    fun workerFactory(): HiltWorkerFactory
}

/**
 * Starts the app against [MockApi], with background work that runs only when the test says so.
 * The test class needs `@HiltAndroidTest`. The orchestrator gives each test its own process, because the
 * settings file allows no second graph.
 */
internal class JourneyRule(
    testInstance: Any,
) : TestRule {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val hiltRule = HiltAndroidRule(testInstance)
    private val composeRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    lateinit var server: MockApi
        private set

    val robot = Robot(composeRule, context)

    private val app =
        object : ExternalResource() {
            override fun before() {
                hiltRule.inject()
                val entryPoint =
                    EntryPointAccessors.fromApplication(context.applicationContext, JourneyEntryPoint::class.java)
                server = entryPoint.server()
                // Before the activity: nothing else configures WorkManager in the test application.
                val configuration =
                    Configuration
                        .Builder()
                        .setWorkerFactory(entryPoint.workerFactory())
                        .setExecutor(SynchronousExecutor())
                        .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(context, configuration)
                scenario = ActivityScenario.launch(MainActivity::class.java)
            }

            override fun after() {
                scenario?.close()
                server.close()
            }
        }

    fun recreate() {
        checkNotNull(scenario).recreate()
    }

    override fun apply(
        base: Statement,
        description: Description,
    ): Statement =
        RuleChain
            .outerRule(hiltRule)
            .around(composeRule)
            .around(app)
            .apply(base, description)
}
