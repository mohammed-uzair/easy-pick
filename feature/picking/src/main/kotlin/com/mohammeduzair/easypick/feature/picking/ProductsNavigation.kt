package com.mohammeduzair.easypick.feature.picking

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object ProductsNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<ProductsKey> { key ->
                val viewModel =
                    hiltViewModel<ProductsViewModel, ProductsViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key.routeNumber) },
                    )
                ProductsRoute(
                    viewModel = viewModel,
                    onOpenPick = { product -> navigator.navigate(PickKey(key.routeNumber, product)) },
                    onClose = navigator::goBack,
                )
            }
        }
}
