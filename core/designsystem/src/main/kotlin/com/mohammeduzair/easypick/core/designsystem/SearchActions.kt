package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.runtime.Immutable

/** What the search field tells its caller. */
@Immutable
data class SearchActions(
    val onQueryChange: (String) -> Unit,
    val onSubmit: () -> Unit,
)
