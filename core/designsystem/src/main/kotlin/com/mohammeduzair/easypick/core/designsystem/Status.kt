package com.mohammeduzair.easypick.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** How one status is painted. Colour is never the only signal, so a status also needs an icon and a text. */
@Immutable
data class StatusStyle(
    val container: Color,
    val content: Color,
    @param:DrawableRes val icon: Int,
)

@Immutable
data class StatusColors(
    val open: StatusStyle,
    val inProgress: StatusStyle,
    val partial: StatusStyle,
    val done: StatusStyle,
)

/** Material has no warning role, so the partial colours are passed in. */
internal fun statusColors(
    scheme: ColorScheme,
    warningContainer: Color,
    onWarningContainer: Color,
) = StatusColors(
    open = StatusStyle(scheme.surfaceContainerHigh, scheme.onSurfaceVariant, R.drawable.ic_status_open),
    inProgress =
        StatusStyle(scheme.tertiaryContainer, scheme.onTertiaryContainer, R.drawable.ic_status_in_progress),
    partial = StatusStyle(warningContainer, onWarningContainer, R.drawable.ic_status_partial),
    done = StatusStyle(scheme.primaryContainer, scheme.onPrimaryContainer, R.drawable.ic_status_done),
)
