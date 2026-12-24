package com.mohammeduzair.easypick.feature.picking

import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.detailPane
import com.mohammeduzair.easypick.core.navigation.listPane
import com.mohammeduzair.easypick.core.navigation.rememberLookaheadEntryDecorator

/** The product list with a pick on top, put together the way the app does it. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun ProductsAndPick(
    products: ProductsState = ProductsSamples.content,
    pick: @Composable () -> Unit,
) {
    NavDisplay(
        backStack = remember { listOf<NavKey>(ProductsKey(140), PickKey(140, 1)) },
        onBack = {},
        entryDecorators =
            listOf(rememberLookaheadEntryDecorator(), rememberSaveableStateHolderNavEntryDecorator()),
        sceneStrategies =
            listOf(
                rememberListDetailSceneStrategy(),
                remember { BottomSheetSceneStrategy() },
            ),
        entryProvider =
            entryProvider {
                entry<ProductsKey>(metadata = listPane { Text("No product") }) {
                    ProductsScreen(products, onIntent = {})
                }
                entry<PickKey>(metadata = detailPane() + BottomSheetSceneStrategy.bottomSheet()) { pick() }
            },
    )
}
