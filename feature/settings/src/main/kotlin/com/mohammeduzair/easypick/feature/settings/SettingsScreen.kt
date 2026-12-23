package com.mohammeduzair.easypick.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.designsystem.LoadingState
import com.mohammeduzair.easypick.core.mvi.CollectEffects

private const val REPOSITORY_URL = "https://github.com/mohammed-uzair/easy-pick"

@Composable
internal fun SettingsRoute(
    onReportProblem: () -> Unit,
    onOpenLicences: () -> Unit,
    onOpenComponents: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val version =
        remember(context) {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }
    val language = languageOf(AppCompatDelegate.getApplicationLocales().toLanguageTags())
    LaunchedEffect(language) { viewModel.onIntent(SettingsIntent.LanguageShown(language)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SettingsEffect.ApplyLanguage -> {
                val locales = effect.language.tag?.let { LocaleListCompat.forLanguageTags(it) }
                AppCompatDelegate.setApplicationLocales(locales ?: LocaleListCompat.getEmptyLocaleList())
            }

            is SettingsEffect.Open -> {
                when (effect.item) {
                    AboutItem.REPOSITORY -> uriHandler.openUri(REPOSITORY_URL)
                    AboutItem.REPORT_PROBLEM -> onReportProblem()
                    AboutItem.LICENCES -> onOpenLicences()
                    AboutItem.COMPONENTS -> onOpenComponents()
                }
            }
        }
    }
    SettingsScreen(state, version, viewModel::onIntent, modifier)
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(title = stringResource(R.string.settings_title), onBack = null, backDescription = "")
        },
    ) { innerPadding ->
        val content =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        if (state.isLoading) {
            LoadingState(stringResource(R.string.settings_loading), content)
        } else {
            Column(content.verticalScroll(rememberScrollState())) {
                WorkSetupSection(state, onIntent)
                AppearanceSection(state, onIntent)
                BehaviourSection(state, onIntent)
                AboutSection(version, onIntent)
            }
        }
    }
    state.dialog?.let { SettingsDialogBox(it, state, onIntent) }
}

private class SettingsStateProvider : PreviewParameterProvider<SettingsState> {
    override val values =
        with(SettingsSamples) { sequenceOf(loading, content, invalidDepot, chosen, discardPicks, pickDate) }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview(
    @PreviewParameter(SettingsStateProvider::class) state: SettingsState,
) {
    EasyPickTheme { SettingsScreen(state, version = "2.0.0", onIntent = {}) }
}
