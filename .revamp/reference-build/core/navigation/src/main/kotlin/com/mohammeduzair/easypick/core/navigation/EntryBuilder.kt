package com.mohammeduzair.easypick.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** Contributed by every feature:impl module with @IntoSet. */
typealias EntryBuilder = EntryProviderScope<NavKey>.(Navigator) -> Unit
