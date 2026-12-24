package com.mohammeduzair.easypick.feature.picking

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.PickKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.ScanPurpose
import com.mohammeduzair.easypick.core.navigation.ScanResultEffect
import com.mohammeduzair.easypick.core.navigation.ScannerKey
import com.mohammeduzair.easypick.core.navigation.listPane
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
            entry<ProductsKey>(
                metadata =
                    listPane {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Text(stringResource(R.string.pick_select_product))
                        }
                    },
            ) { key ->
                val viewModel =
                    hiltViewModel<ProductsViewModel, ProductsViewModel.Factory>(
                        creationCallback = { factory -> factory.create(key.routeNumber) },
                    )
                ScanResultEffect(ScanPurpose.PRODUCT) { viewModel.onIntent(ProductsIntent.CodeScanned(it)) }
                ProductsRoute(
                    viewModel = viewModel,
                    onOpenPick = { product -> navigator.replaceTop(PickKey(key.routeNumber, product)) },
                    // Replacing keeps a second tap from opening a second scanner.
                    onOpenScanner = { navigator.replaceTop(ScannerKey(ScanPurpose.PRODUCT)) },
                    // Also closes a pick that is shown beside the list.
                    onClose = { navigator.closeFrom(key) },
                )
            }
        }
}
