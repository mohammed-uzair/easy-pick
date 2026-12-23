package com.mohammeduzair.easypick.core.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter

/**
 * Reads one barcode with the camera.
 *
 * @param onResult called once, with the text of the first code that counts.
 */
@Composable
internal fun ScannerScreen(
    onResult: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    reader: BarcodeReader = rememberCameraReader(),
) {
    val context = LocalContext.current
    val permission = rememberCameraPermission()
    var cameraFailed by remember { mutableStateOf(false) }
    var isTorchOn by rememberSaveable { mutableStateOf(false) }
    val hasTorch by reader.hasTorch.collectAsStateWithLifecycle()
    val access = if (cameraFailed) CameraAccess.NO_CAMERA else permission.access

    // A reopened camera starts with the torch off, so the button has to as well.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { isTorchOn = false }
    SideEffect(reader, hasTorch, isTorchOn) { reader.setTorch(isTorchOn) }

    ScannerContent(
        state = ScannerState(access, hasTorch, isTorchOn),
        onAction = { action ->
            when (action) {
                ScannerAction.CLOSE -> onClose()
                ScannerAction.REQUEST_PERMISSION -> permission.request()
                ScannerAction.OPEN_SETTINGS -> context.openAppSettings()
                ScannerAction.TOGGLE_TORCH -> isTorchOn = !isTorchOn
            }
        },
        modifier = modifier,
    ) {
        CameraPreview(reader, onResult = onResult, onFailure = { cameraFailed = true })
    }
}

@Composable
private fun rememberCameraReader(): BarcodeReader {
    val context = LocalContext.current.applicationContext
    return remember(context) { CameraBarcodeReader(context) }
}

/** The camera picture. It reads codes only while the screen is started, so a stopped screen frees the camera. */
@Composable
private fun CameraPreview(
    reader: BarcodeReader,
    onResult: (String) -> Unit,
    onFailure: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnFailure by rememberUpdatedState(onFailure)
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var isDelivered by rememberSaveable { mutableStateOf(false) }
    val rotation = view.display?.rotation ?: Surface.ROTATION_0
    val surfaceRequest by reader.surfaceRequest.collectAsStateWithLifecycle()

    LaunchedEffect(reader, owner, viewSize, rotation) {
        if (viewSize == IntSize.Zero) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (isDelivered) return@repeatOnLifecycle
            val text =
                reader
                    .codes(owner, viewSize, rotation)
                    .catch { currentOnFailure() }
                    // A screen that is sliding away is still started; its result would close the one below.
                    .filter { owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
                    .firstConfirmed(ScanFrame)
            if (text != null) {
                isDelivered = true
                currentOnResult(text)
            }
        }
    }

    Box(modifier.fillMaxSize().onSizeChanged { viewSize = it }) {
        surfaceRequest?.let { CameraXViewfinder(surfaceRequest = it, modifier = Modifier.fillMaxSize()) }
    }
}

private class CameraPermission(
    val access: CameraAccess,
    val request: () -> Unit,
)

/** Checked again on every resume, because the user may have changed it in the settings. */
@Composable
private fun rememberCameraPermission(): CameraPermission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var wasRefused by rememberSaveable { mutableStateOf(false) }
    var access by remember { mutableStateOf(context.cameraAccess(activity, wasRefused)) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            wasRefused = !isGranted
            access = context.cameraAccess(activity, wasRefused)
        }
    LifecycleResumeEffect(context, activity) {
        access = context.cameraAccess(activity, wasRefused)
        onPauseOrDispose {}
    }
    return CameraPermission(access) { launcher.launch(Manifest.permission.CAMERA) }
}

private fun Context.cameraAccess(
    activity: Activity?,
    wasRefused: Boolean,
): CameraAccess =
    cameraAccess(
        hasCamera = packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY),
        isGranted = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        shouldShowRationale = activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true,
        wasRefused = wasRefused,
    )

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
}
