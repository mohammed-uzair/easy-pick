package com.mohammeduzair.easypick.core.scanner

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.SurfaceRequest
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.testing.assertAccessible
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

private class FakeLifecycleOwner : LifecycleOwner {
    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle = registry

    var state: Lifecycle.State
        get() = registry.currentState
        set(value) {
            registry.currentState = value
        }
}

/** Stands in for the permission dialog of the system, and allows whatever is asked for. */
private class AllowingPermissionDialog(
    private val application: Application,
) : ActivityResultRegistry() {
    val asked = mutableListOf<Any?>()

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        asked += input
        shadowOf(application).grantPermissions(input as String)
        val granted =
            Intent().putExtra(
                ActivityResultContracts.RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS,
                intArrayOf(PackageManager.PERMISSION_GRANTED),
            )
        dispatchResult(requestCode, Activity.RESULT_OK, granted)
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
    private val owner = FakeLifecycleOwner()
    private val permissionDialog = AllowingPermissionDialog(application)

    private fun show(isGranted: Boolean) {
        shadowOf(application.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        if (isGranted) shadowOf(application).grantPermissions(Manifest.permission.CAMERA)
        composeRule.runOnUiThread { owner.state = Lifecycle.State.RESUMED }
        val registryOwner =
            object : ActivityResultRegistryOwner {
                override val activityResultRegistry: ActivityResultRegistry = permissionDialog
            }
        composeRule.setContent {
            CompositionLocalProvider(
                LocalLifecycleOwner provides owner,
                LocalActivityResultRegistryOwner provides registryOwner,
            ) {
                EasyPickTheme { ScannerScreen(onResult = { results += it }, onClose = { closes++ }, reader = reader) }
            }
        }
        composeRule.waitForIdle()
        composeRule.assertAccessible()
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

    private fun moveTo(state: Lifecycle.State) {
        composeRule.runOnUiThread { owner.state = state }
        composeRule.waitForIdle()
    }

    private fun see(vararg frames: Long) {
        frames.forEach {
            reader.see(it)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `a screen that is leaving delivers nothing until it is resumed again`() {
        show(isGranted = true)
        moveTo(Lifecycle.State.STARTED)

        see(1L, 2L, 3L)
        assertThat(results).isEmpty()

        moveTo(Lifecycle.State.RESUMED)
        see(4L, 5L)
        assertThat(results).containsExactly("4006381333931")
    }

    @Test
    fun `the torch and its button are off after the camera stopped`() {
        show(isGranted = true)
        composeRule.onNodeWithContentDescription("Torch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Torch").assertIsOn()
        assertTorchSays("On")
        composeRule.assertAccessible()

        moveTo(Lifecycle.State.CREATED)
        moveTo(Lifecycle.State.RESUMED)

        composeRule.onNodeWithContentDescription("Torch").assertIsOff()
        assertTorchSays("Off")
        assertThat(reader.isLit).isFalse()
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

    private fun assertTorchSays(state: String) {
        composeRule
            .onNodeWithContentDescription("Torch")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))
    }

    @Test
    fun `every state of the screen has labelled controls of full size`() {
        var state by mutableStateOf(ScannerSamples.scanning)
        composeRule.setContent { EasyPickTheme { ScannerContent(state, onAction = {}) } }

        with(ScannerSamples) { listOf(scanning, explain, ask, denied, noCamera) }.forEach {
            state = it
            composeRule.waitForIdle()
            composeRule.assertAccessible()
        }
    }

    @Test
    @Config(qualifiers = "+ar")
    fun `the torch says in Arabic whether it is on`() {
        composeRule.setContent { EasyPickTheme { ScannerContent(ScannerSamples.scanning, onAction = {}) } }

        composeRule
            .onNodeWithContentDescription("المصباح")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "متوقف"))
        composeRule.assertAccessible()
    }

    @Test
    fun `without permission the camera stays closed`() {
        show(isGranted = false)

        composeRule.onNodeWithText("Camera access").assertExists()
        assertThat(reader.frames.subscriptionCount.value).isEqualTo(0)
    }

    @Test
    fun `the camera permission is asked for after the explanation, and then the camera opens`() {
        show(isGranted = false)
        assertThat(permissionDialog.asked).isEmpty()

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()

        assertThat(permissionDialog.asked).containsExactly(Manifest.permission.CAMERA)
        composeRule.assertAccessible()
        see(1L, 2L)
        assertThat(results).containsExactly("4006381333931")
    }

    @Test
    fun `close leaves a screen without permission`() {
        show(isGranted = false)

        composeRule.onNodeWithContentDescription("Close").performClick()

        assertThat(closes).isEqualTo(1)
    }
}
