package com.mohammeduzair.easypick.feature.home

import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.HomeKey
import com.mohammeduzair.easypick.core.navigation.ProductsKey
import com.mohammeduzair.easypick.core.navigation.RoutesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.StatisticsKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object HomeNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<HomeKey> {
                HomeRoute(
                    onOpenProducts = { number -> navigator.navigate(ProductsKey(number)) },
                    onOpen = { shortcut ->
                        navigator.navigate(
                            when (shortcut) {
                                HomeShortcut.ROUTES -> RoutesKey
                                HomeShortcut.STATISTICS -> StatisticsKey
                                HomeShortcut.SETTINGS -> SettingsKey
                            },
                        )
                    },
                )
            }
        }
}
