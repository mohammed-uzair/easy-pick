package com.mohammeduzair.easypick.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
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
        ModalBottomSheet(onDismissRequest = onBack, properties = properties, sheetState = sheetState) {
            // The sheet keeps clear of the system bars itself, so content that pads for them adds nothing.
            Box(Modifier.consumeWindowInsets(WindowInsets.safeDrawing)) { entry.Content() }
        }
    }

    override suspend fun onRemove() {
        sheetState.hide()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
class BottomSheetSceneStrategy<T : Any> : SceneStrategy<T> {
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
        )
    }

    companion object {
        /** No experimental type in the signature, so features need no opt-in. */
        fun bottomSheet(): Map<String, Any> = metadata { put(BottomSheetKey, ModalBottomSheetProperties()) }
    }

    object BottomSheetKey : NavMetadataKey<ModalBottomSheetProperties>
}
