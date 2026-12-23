package com.mohammeduzair.easypick.feature.routes

import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.RoutesKey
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
                RoutesRoute(onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) })
            }
        }
}
