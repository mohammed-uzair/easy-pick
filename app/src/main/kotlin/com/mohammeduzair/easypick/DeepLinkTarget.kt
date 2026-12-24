package com.mohammeduzair.easypick

import androidx.navigation3.runtime.NavKey

/** Where a link leads. The first key of [stack] is a tab. */
internal data class DeepLinkTarget(
    val stack: List<NavKey>,
)
