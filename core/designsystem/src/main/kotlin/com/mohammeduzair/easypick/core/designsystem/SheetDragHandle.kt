package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * The drag handle of every bottom sheet. The sheet makes it clickable and as large as this content, and the
 * handle of Material alone is narrower than a touch target.
 */
@Composable
fun SheetDragHandle(modifier: Modifier = Modifier) {
    val target = EasyPickTheme.spacing.touchTarget
    Box(modifier.sizeIn(minWidth = target, minHeight = target), contentAlignment = Alignment.Center) {
        BottomSheetDefaults.DragHandle()
    }
}
