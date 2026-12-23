package com.mohammeduzair.easypick.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class Spacing(
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
)

/** How one status is painted. Colour is never the only signal, so a status also needs an icon and a text. */
@Immutable
data class StatusStyle(
    val container: Color,
    val content: Color,
)

@Immutable
data class StatusColors(
    val done: StatusStyle,
)

private val LightStatus = StatusColors(done = StatusStyle(container = Color(0xFF1B6D2F), content = Color.White))
private val DarkStatus = StatusColors(done = StatusStyle(container = Color(0xFF86D98F), content = Color(0xFF003913)))

private val LocalSpacing = staticCompositionLocalOf { Spacing() }
private val LocalStatusColors = staticCompositionLocalOf<StatusColors> { error("EasyPickTheme is missing") }

private val LightColors = lightColorScheme(primary = Color(0xFF00629B))
private val DarkColors = darkColorScheme(primary = Color(0xFF97CBFF))

@Composable
fun EasyPickTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> {
                DarkColors
            }

            else -> {
                LightColors
            }
        }
    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalStatusColors provides if (darkTheme) DarkStatus else LightStatus,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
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
