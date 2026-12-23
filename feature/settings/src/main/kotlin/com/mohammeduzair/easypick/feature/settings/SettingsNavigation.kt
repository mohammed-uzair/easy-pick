package com.mohammeduzair.easypick.feature.settings

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.mohammeduzair.easypick.core.navigation.ComponentCatalogueKey
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.LicencesKey
import com.mohammeduzair.easypick.core.navigation.SettingsKey
import com.mohammeduzair.easypick.core.navigation.TicketKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object SettingsNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<SettingsKey> {
                SettingsRoute(
                    onReportProblem = { navigator.navigate(TicketKey) },
                    onOpenLicences = { navigator.navigate(LicencesKey) },
                    onOpenComponents = { navigator.navigate(ComponentCatalogueKey) },
                )
            }
            entry<LicencesKey> { LicencesScreen(onBack = navigator::goBack) }
            entry<ComponentCatalogueKey> {
                val viewModel = hiltViewModel<CatalogueViewModel>()
                CatalogueScreen(
                    onBack = navigator::goBack,
                    onPositiveFeedback = viewModel::playPositive,
                    onNegativeFeedback = viewModel::playNegative,
                )
            }
        }
}
