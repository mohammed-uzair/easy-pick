package com.mohammeduzair.easypick.core.ui

import android.app.Application
import android.media.ToneGenerator
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.testing.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToneGenerator

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class DeviceFeedbackPlayerTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val vibrator = shadowOf(context.getSystemService(Vibrator::class.java))
    private val settings = FakeSettingsRepository()
    private val player = DeviceFeedbackPlayer(context, settings)

    private fun playedTones() = ShadowToneGenerator.getPlayedTones().map { it.type() }

    @Test
    fun `positive feedback vibrates once and plays the acknowledge tone`() =
        runTest {
            player.positive()

            assertThat(vibrator.milliseconds).isEqualTo(40)
            assertThat(playedTones()).containsExactly(ToneGenerator.TONE_PROP_ACK)
        }

    @Test
    fun `negative feedback vibrates twice and plays the error tone`() =
        runTest {
            player.negative()

            assertThat(vibrator.pattern).isEqualTo(longArrayOf(0, 60, 80, 60))
            assertThat(playedTones()).containsExactly(ToneGenerator.TONE_SUP_ERROR)
        }

    @Test
    fun `with sounds off it only vibrates, and follows the setting when it changes`() =
        runTest {
            settings.emit(AppSettings(soundsEnabled = false))
            player.positive()

            assertThat(vibrator.isVibrating).isTrue()
            assertThat(playedTones()).isEmpty()

            settings.emit(AppSettings(soundsEnabled = true))
            player.positive()

            assertThat(playedTones()).hasSize(1)
        }
}
