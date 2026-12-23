package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlin.math.min

private const val CURVE_OF_HEIGHT = 0.2f
private const val CURVE_OF_WIDTH = 0.08f

// Symmetric, so it needs no mirroring for right-to-left layouts.
private val CurvedBottomShape =
    GenericShape { size, _ ->
        val depth = min(size.height * CURVE_OF_HEIGHT, size.width * CURVE_OF_WIDTH)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height - depth)
        // The control point sits as far below the edge as the sides sit above it, so the curve ends on the edge.
        quadraticTo(size.width / 2, size.height + depth, 0f, size.height - depth)
        close()
    }

/**
 * The coloured header with a curved bottom edge.
 *
 * @param heightFraction share of the window height. The header grows when its content needs more.
 */
@Composable
fun CurvedHeader(
    heightFraction: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val minHeight = with(LocalDensity.current) { (windowHeight * heightFraction).toDp() }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CurvedBottomShape,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(
            modifier =
                Modifier
                    .heightIn(min = minHeight)
                    .padding(
                        start = EasyPickTheme.spacing.medium,
                        end = EasyPickTheme.spacing.medium,
                        bottom = EasyPickTheme.spacing.extraLarge,
                    ),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@PreviewLightDark
@Composable
private fun CurvedHeaderPreview() {
    EasyPickTheme {
        CurvedHeader(heightFraction = 0.25f) { Text("Title", style = MaterialTheme.typography.headlineMedium) }
    }
}
