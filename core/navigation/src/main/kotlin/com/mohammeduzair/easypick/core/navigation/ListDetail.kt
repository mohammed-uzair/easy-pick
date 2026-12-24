package com.mohammeduzair.easypick.core.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable

/** A list that wide windows show beside its detail. No experimental type, so features need no opt-in. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun listPane(detailPlaceholder: @Composable () -> Unit): Map<String, Any> =
    ListDetailSceneStrategy.listPane(detailPlaceholder = { detailPlaceholder() })

/** The detail of [listPane]. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun detailPane(): Map<String, Any> = ListDetailSceneStrategy.detailPane()
