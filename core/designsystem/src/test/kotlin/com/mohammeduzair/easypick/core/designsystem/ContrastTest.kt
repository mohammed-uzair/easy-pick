package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

private const val MINIMUM = 4.5f
private const val GRAPHICS_MINIMUM = 3f

class ContrastTest {
    @Test
    fun `every text pair of the light theme is readable`() = assertReadable(LightColors, LightStatus)

    @Test
    fun `every text pair of the dark theme is readable`() = assertReadable(DarkColors, DarkStatus)

    @Test
    fun `every icon and outline of the light theme stands out`() = assertStandsOut(LightColors, LightStatus)

    @Test
    fun `every icon and outline of the dark theme stands out`() = assertStandsOut(DarkColors, DarkStatus)

    /** Icons, outlines, the focus colour and the indicator of the chosen tab. `outlineVariant` is decoration. */
    private fun assertStandsOut(
        colors: ColorScheme,
        status: StatusColors,
    ) {
        val graphics = listOf(colors.outline, colors.primary, colors.error, colors.onSurfaceVariant)
        val onSurfaces =
            surfaces(colors).flatMap { surface -> graphics.map { "$it on $surface" to (it to surface) } }.toMap()
        for ((name, pair) in onSurfaces + statusPairs(status)) {
            assertWithMessage(name).that(contrast(pair.first, pair.second)).isAtLeast(GRAPHICS_MINIMUM)
        }
    }

    private fun assertReadable(
        colors: ColorScheme,
        status: StatusColors,
    ) {
        val pairs = textPairs(colors) + surfacePairs(colors) + statusPairs(status)
        for ((name, pair) in pairs) {
            assertWithMessage(name).that(contrast(pair.first, pair.second)).isAtLeast(MINIMUM)
        }
    }

    private fun textPairs(c: ColorScheme) =
        mapOf(
            "primary" to (c.onPrimary to c.primary),
            "primaryContainer" to (c.onPrimaryContainer to c.primaryContainer),
            "secondary" to (c.onSecondary to c.secondary),
            "secondaryContainer" to (c.onSecondaryContainer to c.secondaryContainer),
            "tertiary" to (c.onTertiary to c.tertiary),
            "tertiaryContainer" to (c.onTertiaryContainer to c.tertiaryContainer),
            "error" to (c.onError to c.error),
            "errorContainer" to (c.onErrorContainer to c.errorContainer),
            "background" to (c.onBackground to c.background),
            "surfaceVariant" to (c.onSurfaceVariant to c.surfaceVariant),
            "inverseSurface" to (c.inverseOnSurface to c.inverseSurface),
            "inversePrimary" to (c.inversePrimary to c.inverseSurface),
            "primaryFixed" to (c.onPrimaryFixed to c.primaryFixed),
            "primaryFixedDim" to (c.onPrimaryFixedVariant to c.primaryFixedDim),
            "secondaryFixed" to (c.onSecondaryFixed to c.secondaryFixed),
            "secondaryFixedDim" to (c.onSecondaryFixedVariant to c.secondaryFixedDim),
            "tertiaryFixed" to (c.onTertiaryFixed to c.tertiaryFixed),
            "tertiaryFixedDim" to (c.onTertiaryFixedVariant to c.tertiaryFixedDim),
        )

    /** Body text and text buttons sit on any surface. */
    private fun surfacePairs(c: ColorScheme): Map<String, Pair<Color, Color>> {
        val texts = listOf(c.onSurface, c.onSurfaceVariant, c.primary, c.error)
        return surfaces(c)
            .flatMap { surface -> texts.map { text -> "$text on $surface" to (text to surface) } }
            .toMap()
    }

    private fun surfaces(c: ColorScheme) =
        listOf(
            c.surface,
            c.surfaceDim,
            c.surfaceBright,
            c.surfaceContainerLowest,
            c.surfaceContainerLow,
            c.surfaceContainer,
            c.surfaceContainerHigh,
            c.surfaceContainerHighest,
        )

    private fun statusPairs(s: StatusColors) =
        listOf("open" to s.open, "inProgress" to s.inProgress, "partial" to s.partial, "done" to s.done)
            .associate { (name, style) -> name to (style.content to style.container) }

    private fun contrast(
        first: Color,
        second: Color,
    ): Float {
        val a = first.luminance() + 0.05f
        val b = second.luminance() + 0.05f
        return maxOf(a, b) / minOf(a, b)
    }
}
