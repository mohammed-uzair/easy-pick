package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics

/**
 * Makes a row one node that is read as [text]. The click action and role of the row stay, wherever
 * this stands in the chain. Give the texts inside the row `clearAndSetSemantics {}`, or they are
 * read a second time.
 */
fun Modifier.spokenRow(text: String): Modifier = semantics(mergeDescendants = true) { contentDescription = text }

/** Names a dialog, sheet or pane, so that a screen reader says it when it appears. */
fun Modifier.announcedTitle(title: String): Modifier = semantics { paneTitle = title }
