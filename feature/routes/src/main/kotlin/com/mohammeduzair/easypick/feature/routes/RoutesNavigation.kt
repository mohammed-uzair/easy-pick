package com.mohammeduzair.easypick.feature.routes

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.ScanPurpose
import com.mohammeduzair.easypick.core.navigation.ScanResultEffect
import com.mohammeduzair.easypick.core.navigation.ScannerKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object RoutesNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<RoutesKey> {
                val viewModel = hiltViewModel<RoutesViewModel>()
                ScanResultEffect(ScanPurpose.ROUTE) { code -> viewModel.onIntent(RoutesIntent.CodeScanned(code)) }
                RoutesRoute(
                    onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) },
                    onOpenScanner = { navigator.navigate(ScannerKey(ScanPurpose.ROUTE)) },
                    viewModel = viewModel,
                )
            }
        }
}
