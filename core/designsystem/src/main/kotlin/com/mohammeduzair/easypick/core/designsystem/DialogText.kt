package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.runtime.Immutable

/** @param dismissLabel null for an information dialog, which has only the confirm button. */
@Immutable
data class DialogText(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val dismissLabel: String? = null,
)
