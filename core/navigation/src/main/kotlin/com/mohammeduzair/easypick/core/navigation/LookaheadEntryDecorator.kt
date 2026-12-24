package com.mohammeduzair.easypick.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.LookaheadScope
import androidx.navigation3.runtime.NavEntryDecorator

/**
 * Gives each destination a lookahead scope of its own. The two pane scene lays out under one and the other
 * scenes don't, and a destination that moves out of one on a resize would crash on its next measure.
 */
@Composable
fun <T : Any> rememberLookaheadEntryDecorator(): NavEntryDecorator<T> =
    remember { NavEntryDecorator(decorate = { entry -> LookaheadScope { entry.Content() } }) }
