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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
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
import com.mohammeduzair.easypick.core.designsystem.readableWidth
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import kotlinx.coroutines.launch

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
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val version =
        remember(context) {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }
    val language = languageOf(AppCompatDelegate.getApplicationLocales().toLanguageTags())
    SideEffect(language) { viewModel.onIntent(SettingsIntent.LanguageShown(language)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SettingsEffect.ApplyLanguage -> {
                val locales = effect.language.tag?.let { LocaleListCompat.forLanguageTags(it) }
                AppCompatDelegate.setApplicationLocales(locales ?: LocaleListCompat.getEmptyLocaleList())
            }

            is SettingsEffect.Open -> {
                when (effect.item) {
                    AboutItem.REPOSITORY -> {
                        if (!uriHandler.tryOpen(REPOSITORY_URL)) {
                            val message = resources.getString(R.string.settings_no_browser)
                            // Launched: showSnackbar suspends, and the next effect must not wait.
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        }
                    }

                    AboutItem.REPORT_PROBLEM -> {
                        onReportProblem()
                    }

                    AboutItem.LICENCES -> {
                        onOpenLicences()
                    }

                    AboutItem.COMPONENTS -> {
                        onOpenComponents()
                    }
                }
            }
        }
    }
    SettingsScreen(state, version, viewModel::onIntent, modifier, snackbarHostState)
}

/** False when the device has nothing that can show the address. */
private fun UriHandler.tryOpen(url: String): Boolean =
    try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            Column(content.verticalScroll(rememberScrollState()).readableWidth()) {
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
