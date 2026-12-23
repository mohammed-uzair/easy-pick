package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class Spacing(
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val compact: Dp = 12.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    /** Larger than the Material minimum, because users may wear gloves. */
    val touchTarget: Dp = 56.dp,
)

internal val EasyPickShapes =
    Shapes(
        small = RoundedCornerShape(8.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/** Digits of equal width, so that counts don't jump while they change. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
