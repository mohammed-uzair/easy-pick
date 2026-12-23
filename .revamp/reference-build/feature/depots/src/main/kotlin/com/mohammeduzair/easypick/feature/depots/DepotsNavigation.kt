package com.mohammeduzair.easypick.feature.depots

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import com.mohammeduzair.easypick.core.navigation.BottomSheetSceneStrategy
import com.mohammeduzair.easypick.core.navigation.DepotActionsKey
import com.mohammeduzair.easypick.core.navigation.DepotKey
import com.mohammeduzair.easypick.core.navigation.DepotsKey
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object DepotsNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<DepotsKey> {
                DepotsRoute(onOpenDetail = { code -> navigator.navigate(DepotKey(code)) })
            }
            entry<DepotKey> { key ->
                val viewModel =
                    hiltViewModel<DepotDetailViewModel, DepotDetailViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key) },
                    )
                val state by viewModel.state.collectAsStateWithLifecycle()
                CollectEffects(viewModel.effects) { effect ->
                    when (effect) {
                        is DepotDetailEffect.OpenActions -> navigator.navigate(DepotActionsKey(effect.code))
                    }
                }
                DepotDetailScreen(state, viewModel::onIntent)
            }
            entry<DepotActionsKey>(metadata = BottomSheetSceneStrategy.bottomSheet()) { key ->
                DepotActionsSheet(key.code, onClose = navigator::goBack)
            }
        }
}
