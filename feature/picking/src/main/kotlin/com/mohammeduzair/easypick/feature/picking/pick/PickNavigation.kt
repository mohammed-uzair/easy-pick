package com.mohammeduzair.easypick.feature.picking.pick

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.PickKey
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
            entry<PickKey>(metadata = BottomSheetSceneStrategy.bottomSheet()) { key ->
                val viewModel =
                    hiltViewModel<PickViewModel, PickViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key.routeNumber, key.productNumber) },
                    )
                PickRoute(viewModel = viewModel, onClose = navigator::goBack)
            }
        }
}
