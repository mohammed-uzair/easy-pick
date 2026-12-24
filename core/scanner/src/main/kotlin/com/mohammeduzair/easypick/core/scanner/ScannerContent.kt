package com.mohammeduzair.easypick.core.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.designsystem.MessageState

private const val SCRIM_ALPHA = 0.6f

internal data class ScannerState(
    val access: CameraAccess,
    val hasTorch: Boolean = false,
    val isTorchOn: Boolean = false,
)

internal enum class ScannerAction {
    CLOSE,
    REQUEST_PERMISSION,
    OPEN_SETTINGS,
    TOGGLE_TORCH,
}

/** @param preview the camera picture, drawn only once access is granted. */
@Composable
internal fun ScannerContent(
    state: ScannerState,
    onAction: (ScannerAction) -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit = {},
) {
    if (state.access == CameraAccess.GRANTED) {
        Viewfinder(state, onAction, modifier, preview)
    } else {
        NoPreview(state.access, onAction, modifier)
    }
}

@Composable
private fun Viewfinder(
    state: ScannerState,
    onAction: (ScannerAction) -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        preview()
        FrameOverlay(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(EasyPickTheme.spacing.medium)) {
            FilledTonalIconButton(
                onClick = { onAction(ScannerAction.CLOSE) },
                modifier = Modifier.align(Alignment.TopStart).size(EasyPickTheme.spacing.touchTarget),
            ) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.scanner_close))
            }
            if (state.hasTorch) {
                val torchState =
                    stringResource(
                        if (state.isTorchOn) R.string.scanner_torch_on else R.string.scanner_torch_off,
                    )
                FilledTonalIconToggleButton(
                    checked = state.isTorchOn,
                    onCheckedChange = { onAction(ScannerAction.TOGGLE_TORCH) },
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(EasyPickTheme.spacing.touchTarget)
                            .semantics { stateDescription = torchState },
                ) {
                    Icon(painterResource(R.drawable.ic_torch), stringResource(R.string.scanner_torch))
                }
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Text(
                    text = stringResource(R.string.scanner_hint),
                    modifier =
                        Modifier.padding(
                            horizontal = EasyPickTheme.spacing.large,
                            vertical = EasyPickTheme.spacing.compact,
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Dims everything but [ScanFrame] and outlines it. The frame is centred, so it needs no mirroring. */
@Composable
private fun FrameOverlay(modifier: Modifier = Modifier) {
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA)
    val outline = MaterialTheme.colorScheme.primary
    val radius = EasyPickTheme.spacing.medium
    val stroke = EasyPickTheme.spacing.extraSmall
    Canvas(modifier) {
        val topLeft = Offset(size.width * ScanFrame.left, size.height * ScanFrame.top)
        val frame =
            Size(size.width * (ScanFrame.right - ScanFrame.left), size.height * (ScanFrame.bottom - ScanFrame.top))
        val corner = CornerRadius(radius.toPx())
        val cutOut =
            Path().apply {
                addRoundRect(
                    RoundRect(topLeft.x, topLeft.y, topLeft.x + frame.width, topLeft.y + frame.height, corner),
                )
            }
        clipPath(cutOut, ClipOp.Difference) { drawRect(scrim) }
        drawRoundRect(outline, topLeft, frame, corner, Stroke(stroke.toPx()))
    }
}

@Composable
private fun NoPreview(
    access: CameraAccess,
    onAction: (ScannerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(
                title = stringResource(R.string.scanner_title),
                onBack = { onAction(ScannerAction.CLOSE) },
                backDescription = stringResource(R.string.scanner_close),
            )
        },
    ) { innerPadding ->
        val content = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        when (access) {
            CameraAccess.EXPLAIN -> {
                MessageState(
                    title = stringResource(R.string.scanner_explain_title),
                    message = stringResource(R.string.scanner_explain_message),
                    modifier = content,
                    actionLabel = stringResource(R.string.scanner_explain_action),
                    onAction = { onAction(ScannerAction.REQUEST_PERMISSION) },
                )
            }

            CameraAccess.ASK -> {
                MessageState(
                    title = stringResource(R.string.scanner_ask_title),
                    message = stringResource(R.string.scanner_ask_message),
                    modifier = content,
                    actionLabel = stringResource(R.string.scanner_ask_action),
                    onAction = { onAction(ScannerAction.REQUEST_PERMISSION) },
                )
            }

            CameraAccess.DENIED -> {
                MessageState(
                    title = stringResource(R.string.scanner_denied_title),
                    message = stringResource(R.string.scanner_denied_message),
                    modifier = content,
                    actionLabel = stringResource(R.string.scanner_denied_action),
                    onAction = { onAction(ScannerAction.OPEN_SETTINGS) },
                )
            }

            CameraAccess.NO_CAMERA -> {
                MessageState(
                    title = stringResource(R.string.scanner_no_camera_title),
                    message = stringResource(R.string.scanner_no_camera_message),
                    modifier = content,
                )
            }

            CameraAccess.GRANTED -> {
                Unit
            }
        }
    }
}

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object ScannerSamples {
    val scanning = ScannerState(CameraAccess.GRANTED, hasTorch = true)
    val explain = ScannerState(CameraAccess.EXPLAIN)
    val ask = ScannerState(CameraAccess.ASK)
    val denied = ScannerState(CameraAccess.DENIED)
    val noCamera = ScannerState(CameraAccess.NO_CAMERA)
}

private class ScannerStateProvider : PreviewParameterProvider<ScannerState> {
    override val values = with(ScannerSamples) { sequenceOf(scanning, explain, ask, denied, noCamera) }
}

@PreviewLightDark
@Composable
private fun ScannerContentPreview(
    @PreviewParameter(ScannerStateProvider::class) state: ScannerState,
) {
    EasyPickTheme { ScannerContent(state, onAction = {}) }
}
