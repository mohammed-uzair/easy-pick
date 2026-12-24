package com.mohammeduzair.easypick.feature.routes

import androidx.compose.runtime.SideEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.PendingRouteLink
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
    fun entries(pending: PendingRouteLink): EntryBuilder =
        { navigator ->
            entry<RoutesKey> {
                val viewModel = hiltViewModel<RoutesViewModel>()
                ScanResultEffect(ScanPurpose.ROUTE) { code -> viewModel.onIntent(RoutesIntent.CodeScanned(code)) }
                SideEffect(pending.routeNumber) {
                    pending.routeNumber?.let {
                        viewModel.onIntent(RoutesIntent.LinkOpened(it))
                        pending.routeNumber = null
                    }
                }
                RoutesRoute(
                    onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) },
                    onOpenScanner = { navigator.navigate(ScannerKey(ScanPurpose.ROUTE)) },
                    viewModel = viewModel,
                )
            }
        }
}
