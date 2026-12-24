package com.mohammeduzair.easypick.feature.picking.pick

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.detailPane
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object PickNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<PickKey>(
                // One view model per route, so that another product doesn't start the sheet anew.
                clazzContentKey = { key -> "pick_${key.routeNumber}" },
                metadata = detailPane() + BottomSheetSceneStrategy.bottomSheet(),
            ) { key ->
                val viewModel =
                    hiltViewModel<PickViewModel, PickViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key.routeNumber, key.productNumber) },
                    )
                // Beside the list, another product can be opened while this one is shown.
                LaunchedEffect(key.productNumber) {
                    viewModel.onIntent(PickIntent.ProductRequested(key.productNumber))
                }
                PickRoute(
                    viewModel = viewModel,
                    onClose = navigator::goBack,
                    // The key follows Skip and Previous, so that opening the earlier product again works.
                    onMoved = { product -> navigator.replaceTop(PickKey(key.routeNumber, product)) },
                    // For the pane. The sheet has used these insets up already.
                    modifier =
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.End,
                            ),
                        ),
                )
            }
        }
}
