package com.mohammeduzair.easypick.feature.routes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.LoadingState
import com.mohammeduzair.easypick.core.designsystem.MessageState
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.resolve
import com.mohammeduzair.easypick.core.ui.toUiText
import kotlinx.coroutines.launch

@Composable
internal fun RoutesRoute(
    onOpenProducts: (Int) -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    SideEffect(arabic) { viewModel.onIntent(RoutesIntent.LanguageChanged(arabic)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is RoutesEffect.OpenProducts -> {
                onOpenProducts(effect.number)
            }

            RoutesEffect.OpenScanner -> {
                onOpenScanner()
            }

            // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
            is RoutesEffect.ShowMessage -> {
                scope.launch { snackbarHostState.showSnackbar(effect.message.resolve(resources)) }
            }

            is RoutesEffect.ShowUnknownRoute -> {
                val number = formattedId(effect.number, resources.configuration.locales[0])
                scope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.routes_unknown_route, number))
                }
            }
        }
    }
    RoutesScreen(state, viewModel::onIntent, modifier, snackbarHostState)
}

@Composable
internal fun RoutesScreen(
    state: RoutesState,
    onIntent: (RoutesIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        // The header reaches behind the status bar, so only the other sides are padded here.
        val direction = LocalLayoutDirection.current
        val sides =
            PaddingValues(
                start = innerPadding.calculateStartPadding(direction),
                end = innerPadding.calculateEndPadding(direction),
                bottom = innerPadding.calculateBottomPadding(),
            )
        val content =
            Modifier
                .fillMaxSize()
                .padding(sides)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        val error = state.error
        when {
            state.isLoading -> {
                LoadingState(stringResource(R.string.routes_loading), content)
            }

            state.totalCount > 0 -> {
                RoutesContent(state, onIntent, innerPadding.calculateTopPadding(), content)
            }

            error != null -> {
                MessageState(
                    title = stringResource(R.string.routes_failed_title),
                    message = error.toUiText().asString(),
                    modifier = content,
                    actionLabel = stringResource(R.string.routes_retry),
                    onAction = { onIntent(RoutesIntent.RetryClicked) },
                )
            }

            else -> {
                MessageState(
                    title = stringResource(R.string.routes_empty_title),
                    message = stringResource(R.string.routes_empty_message),
                    modifier = content,
                    actionLabel = stringResource(R.string.routes_refresh),
                    onAction = { onIntent(RoutesIntent.RefreshRequested) },
                )
            }
        }
    }
    RoutesOverlays(state, onIntent)
}

private class RoutesStateProvider : PreviewParameterProvider<RoutesState> {
    override val values =
        with(RoutesSamples) {
            sequenceOf(loading, content, noMatch, empty, offline, failed, claiming, confirm, served, locked)
        }
}

@PreviewLightDark
@Composable
private fun RoutesScreenPreview(
    @PreviewParameter(RoutesStateProvider::class) state: RoutesState,
) {
    EasyPickTheme { RoutesScreen(state, onIntent = {}) }
}
