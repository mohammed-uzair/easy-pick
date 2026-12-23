package com.mohammeduzair.easypick.core.scanner

import android.content.Context
import android.graphics.Rect
import android.util.Rational
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow

internal class CameraBarcodeReader(
    private val context: Context,
) : BarcodeReader {
    private val requests = MutableStateFlow<SurfaceRequest?>(null)
    private val torchAvailable = MutableStateFlow(false)
    private var camera: Camera? = null

    override val surfaceRequest: StateFlow<SurfaceRequest?> = requests
    override val hasTorch: StateFlow<Boolean> = torchAvailable

    override fun setTorch(isOn: Boolean) {
        camera?.cameraControl?.enableTorch(isOn)
    }

    override fun codes(
        owner: LifecycleOwner,
        viewSize: IntSize,
        displayRotation: Int,
    ): Flow<ScannedCode> =
        callbackFlow {
            val provider = ProcessCameraProvider.awaitInstance(context)
            val scanner =
                BarcodeScanning.getClient(
                    BarcodeScannerOptions
                        .Builder()
                        .setBarcodeFormats(
                            Barcode.FORMAT_EAN_13,
                            Barcode.FORMAT_EAN_8,
                            Barcode.FORMAT_CODE_128,
                            Barcode.FORMAT_QR_CODE,
                        ).build(),
                )
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider { requests.value = it }
            val analysis = ImageAnalysis.Builder().build()
            analysis.setAnalyzer(ContextCompat.getMainExecutor(context), FrameAnalyzer(scanner) { trySend(it) })
            try {
                val selector =
                    if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                val viewPort = ViewPort.Builder(Rational(viewSize.width, viewSize.height), displayRotation).build()
                val useCases =
                    UseCaseGroup
                        .Builder()
                        .setViewPort(viewPort)
                        .addUseCase(preview)
                        .addUseCase(analysis)
                        .build()
                val bound = provider.bindToLifecycle(owner, selector, useCases)
                camera = bound
                torchAvailable.value = bound.cameraInfo.hasFlashUnit()
                awaitClose()
            } finally {
                analysis.clearAnalyzer()
                provider.unbind(preview, analysis)
                scanner.close()
                camera = null
                torchAvailable.value = false
                requests.value = null
            }
        }
}

private class FrameAnalyzer(
    private val scanner: BarcodeScanner,
    private val onCode: (ScannedCode) -> Unit,
) : ImageAnalysis.Analyzer {
    private var frames = 0L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(image: ImageProxy) {
        val media = image.image
        if (media == null) {
            image.close()
            return
        }
        val frame = frames++
        val rotation = image.imageInfo.rotationDegrees
        val crop = image.cropRect.toBox()
        scanner
            .process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener { barcodes ->
                barcodes.forEach { barcode ->
                    val text = barcode.rawValue
                    val box = barcode.boundingBox
                    if (text != null && box != null) {
                        val bounds = visibleBounds(box.toBox(), crop, image.width, image.height, rotation)
                        onCode(ScannedCode(text, bounds, frame))
                    }
                }
            }
            // The next frame arrives only after this one is closed.
            .addOnCompleteListener { image.close() }
    }
}

private fun Rect.toBox() = Box(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
