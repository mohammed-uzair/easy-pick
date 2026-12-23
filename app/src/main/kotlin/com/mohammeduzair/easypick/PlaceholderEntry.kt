package com.mohammeduzair.easypick

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.mohammeduzair.easypick.core.designsystem.MessageState

/** Stands in for a destination that no feature provides yet. */
internal fun placeholderEntry(key: NavKey): NavEntry<NavKey> =
    NavEntry(key) {
        MessageState(
            title = stringResource(R.string.placeholder_title),
            message = stringResource(R.string.placeholder_message),
            modifier = Modifier.safeDrawingPadding(),
        )
    }
