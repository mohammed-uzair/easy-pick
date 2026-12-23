package com.mohammeduzair.easypick.core.scanner

import androidx.camera.core.SurfaceRequest
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The camera and the decoder behind the scanner screen. */
internal interface BarcodeReader {
    /** What the preview draws, while the camera is open. */
    val surfaceRequest: StateFlow<SurfaceRequest?>

    val hasTorch: StateFlow<Boolean>

    fun setTorch(isOn: Boolean)

    /**
     * Opens the camera while collected and closes it when the collection ends.
     *
     * @param viewSize the size of the preview, so that only what the user sees is reported.
     * @param displayRotation one of the `Surface.ROTATION_` values.
     */
    fun codes(
        owner: LifecycleOwner,
        viewSize: IntSize,
        displayRotation: Int,
    ): Flow<ScannedCode>
}
