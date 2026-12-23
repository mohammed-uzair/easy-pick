package com.mohammeduzair.easypick.core.scanner

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.camera.core.SurfaceRequest
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.LifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private class FakeBarcodeReader : BarcodeReader {
    val frames = MutableSharedFlow<ScannedCode>(extraBufferCapacity = 16)
    var isLit = false

    override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val hasTorch = MutableStateFlow(true)

    override fun setTorch(isOn: Boolean) {
        isLit = isOn
    }

    override fun codes(
        owner: LifecycleOwner,
        viewSize: IntSize,
        displayRotation: Int,
    ): Flow<ScannedCode> = frames

    fun see(frame: Long) {
        frames.tryEmit(ScannedCode("4006381333931", Box(0.3f, 0.4f, 0.7f, 0.6f), frame))
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ScannerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val reader = FakeBarcodeReader()
    private val results = mutableListOf<String>()
    private var closes = 0

    private fun show(isGranted: Boolean) {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        if (isGranted) shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        composeRule.setContent {
            EasyPickTheme { ScannerScreen(onResult = { results += it }, onClose = { closes++ }, reader = reader) }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `repeated frames deliver one result`() {
        show(isGranted = true)

        (1L..5L).forEach {
            reader.see(it)
            composeRule.waitForIdle()
        }

        assertThat(results).containsExactly("4006381333931")
        assertThat(reader.frames.subscriptionCount.value).isEqualTo(0)
    }

    @Test
    fun `the torch button switches the torch and close leaves`() {
        show(isGranted = true)

        composeRule.onNodeWithContentDescription("Torch").performClick()
        composeRule.waitForIdle()
        assertThat(reader.isLit).isTrue()

        composeRule.onNodeWithContentDescription("Close").performClick()
        assertThat(closes).isEqualTo(1)
    }

    @Test
    fun `without permission the camera stays closed`() {
        show(isGranted = false)

        composeRule.onNodeWithText("Camera access").assertExists()
        assertThat(reader.frames.subscriptionCount.value).isEqualTo(0)
    }

    @Test
    fun `close leaves a screen without permission`() {
        show(isGranted = false)

        composeRule.onNodeWithContentDescription("Close").performClick()

        assertThat(closes).isEqualTo(1)
    }
}
