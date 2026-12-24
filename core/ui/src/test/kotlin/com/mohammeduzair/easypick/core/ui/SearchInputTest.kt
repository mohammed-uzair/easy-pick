package com.mohammeduzair.easypick.core.ui

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.speech.RecognizerIntent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.assertAccessible
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Answers in place of the recogniser. */
private class FakeRecognizer : ActivityResultRegistry() {
    val requests = mutableListOf<Intent>()
    var answer = ActivityResult(Activity.RESULT_CANCELED, null)

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        requests += input as Intent
        dispatchResult(requestCode, answer.resultCode, answer.data)
    }

    fun hears(vararg results: String) {
        val data = Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, ArrayList(results.toList()))
        answer = ActivityResult(Activity.RESULT_OK, data)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SearchInputTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val recognizer = FakeRecognizer()
    private val spoken = mutableListOf<String>()
    private var scans = 0

    private fun installRecognizer() {
        val packages = shadowOf(ApplicationProvider.getApplicationContext<Application>().packageManager)
        val component = ComponentName("speech.service", "speech.service.RecognizeActivity")
        packages.addActivityIfNotPresent(component)
        packages.addIntentFilterForActivity(
            component,
            IntentFilter(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { addCategory(Intent.CATEGORY_DEFAULT) },
        )
    }

    private fun show(speech: SpeechInput? = null) {
        val owner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = recognizer
            }
        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                EasyPickTheme {
                    SearchInputButtons(
                        onScan = { scans++ },
                        onSpeak = { spoken += it },
                        speech = speech ?: rememberSpeechInput { spoken += it },
                    )
                }
            }
        }
        composeRule.assertAccessible()
    }

    private fun speak() {
        composeRule.onNodeWithContentDescription("Search by voice").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `without a speech service only scanning is offered`() {
        show()

        composeRule.onNodeWithContentDescription("Scan a code").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search by voice").assertDoesNotExist()
    }

    @Test
    fun `each button calls its own action`() {
        var starts = 0
        show(SpeechInput(isAvailable = true) { starts++ })

        composeRule.onNodeWithContentDescription("Scan a code").performClick()
        assertThat(scans).isEqualTo(1)
        assertThat(starts).isEqualTo(0)

        speak()
        assertThat(starts).isEqualTo(1)
        assertThat(scans).isEqualTo(1)
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `the recogniser is asked for the language of the app`() {
        installRecognizer()
        show()

        composeRule.onNodeWithContentDescription("البحث بالصوت").performClick()

        val request = recognizer.requests.single()
        assertThat(request.action).isEqualTo(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        assertThat(request.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)).startsWith("ar")
    }

    @Test
    fun `only the first thing heard is reported`() {
        installRecognizer()
        recognizer.hears("north route", "north root")
        show()

        speak()

        assertThat(spoken).containsExactly("north route")
    }

    @Test
    fun `a cancel and silence report nothing`() {
        installRecognizer()
        show()

        speak()
        recognizer.hears(" ")
        speak()
        recognizer.hears()
        speak()

        assertThat(recognizer.requests).hasSize(3)
        assertThat(spoken).isEmpty()
    }
}
