package com.mohammeduzair.easypick.core.ui

import androidx.compose.runtime.Immutable
import com.mohammeduzair.easypick.core.model.ListFilter

/** @param onDismiss called by "Show results", the back gesture and a swipe or tap outside. */
@Immutable
data class FilterActions(
    val onChange: (ListFilter) -> Unit,
    val onReset: () -> Unit,
    val onDismiss: () -> Unit,
)
