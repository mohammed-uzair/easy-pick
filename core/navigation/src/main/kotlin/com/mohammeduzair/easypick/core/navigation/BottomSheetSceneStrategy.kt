package com.mohammeduzair.easypick.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

@OptIn(ExperimentalMaterial3Api::class)
internal data class BottomSheetScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val entry: NavEntry<T>,
    private val properties: ModalBottomSheetProperties,
    private val onBack: () -> Unit,
    private val dragHandle: @Composable () -> Unit,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    private lateinit var sheetState: SheetState

    override val content: @Composable (() -> Unit) = {
        // Without the half open stop, so that a sheet with text fields is never cut off.
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            )
        ModalBottomSheet(
            onDismissRequest = onBack,
            properties = properties,
            sheetState = sheetState,
            dragHandle = dragHandle,
        ) {
            // The sheet keeps clear of the system bars itself, so content that pads for them adds nothing.
            Box(Modifier.consumeWindowInsets(WindowInsets.safeDrawing)) { entry.Content() }
        }
    }

    override suspend fun onRemove() {
        sheetState.hide()
    }
}

/** @param dragHandle the handle on top of the sheet. The sheet makes it clickable at the size it has. */
@OptIn(ExperimentalMaterial3Api::class)
class BottomSheetSceneStrategy<T : Any>(
    private val dragHandle: @Composable () -> Unit = { MinimumDragHandle() },
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val last = entries.lastOrNull() ?: return null
        val properties = last.metadata[BottomSheetKey] ?: return null
        return BottomSheetScene(
            key = last.contentKey,
            previousEntries = entries.dropLast(1),
            overlaidEntries = entries.dropLast(1),
            entry = last,
            properties = properties,
            onBack = onBack,
            dragHandle = dragHandle,
        )
    }

    companion object {
        /** No experimental type in the signature, so features need no opt-in. */
        fun bottomSheet(): Map<String, Any> = metadata { put(BottomSheetKey, ModalBottomSheetProperties()) }
    }

    object BottomSheetKey : NavMetadataKey<ModalBottomSheetProperties>
}

/** The handle of Material is narrower than the smallest touch target, which this one keeps to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinimumDragHandle(modifier: Modifier = Modifier) {
    val target = LocalMinimumInteractiveComponentSize.current
    Box(modifier.sizeIn(minWidth = target, minHeight = target), contentAlignment = Alignment.Center) {
        BottomSheetDefaults.DragHandle()
    }
}
