package com.mohammeduzair.easypick.core.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * The speech recogniser of the device.
 *
 * @param isAvailable false when no app on the device can take speech.
 * @param start opens the recogniser.
 */
@Immutable
class SpeechInput(
    val isAvailable: Boolean,
    val start: () -> Unit,
)

/** @param onSpoken called with what was said, in the language of the app. Silence and a cancel report nothing. */
@Composable
fun rememberSpeechInput(onSpoken: (String) -> Unit): SpeechInput {
    // Previews have nothing that could start another app.
    if (LocalActivityResultRegistryOwner.current == null) return SpeechInput(isAvailable = false, start = {})
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val currentOnSpoken by rememberUpdatedState(onSpoken)
    val isAvailable = remember(context) { speechIntent(language).resolveActivity(context.packageManager) != null }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let(currentOnSpoken)
            }
        }
    return SpeechInput(isAvailable) {
        try {
            launcher.launch(speechIntent(language))
        } catch (ignored: ActivityNotFoundException) {
            // The recogniser was removed or disabled after the button was drawn.
        }
    }
}

private fun speechIntent(language: String): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
