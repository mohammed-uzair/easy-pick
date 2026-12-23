package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalSpacing = staticCompositionLocalOf { Spacing() }
private val LocalStatusColors = staticCompositionLocalOf<StatusColors> { error("EasyPickTheme is missing") }

@Composable
fun EasyPickTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalStatusColors provides if (darkTheme) DarkStatus else LightStatus,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = EasyPickShapes,
            content = content,
        )
    }
}

object EasyPickTheme {
    val spacing: Spacing
        @Composable @ReadOnlyComposable
        get() = LocalSpacing.current
    val status: StatusColors
        @Composable @ReadOnlyComposable
        get() = LocalStatusColors.current
    val colorScheme
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme
}
