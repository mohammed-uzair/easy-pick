package com.mohammeduzair.easypick.feature.depots

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

@Composable
internal fun DepotsRoute(
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DepotsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is DepotsEffect.OpenDetail -> {
                onOpenDetail(effect.code)
            }

            // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
            is DepotsEffect.ShowMessage -> {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(effect.error.messageRes())) }
            }
        }
    }
    DepotsScreen(state, viewModel::onIntent, modifier, snackbarHostState)
}

@Composable
internal fun DepotsScreen(
    state: DepotsState,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Title(stringResource(R.string.depots_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val content =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        val error = state.error
        when {
            state.isLoading -> {
                Loading(content)
            }

            state.totalCount > 0 -> {
                DepotList(state, onIntent, content)
            }

            error != null -> {
                Message(
                    text = stringResource(error.messageRes()),
                    action = stringResource(R.string.depots_retry),
                    onAction = { onIntent(DepotsIntent.RetryClicked) },
                    modifier = content,
                )
            }

            else -> {
                Message(
                    text = stringResource(R.string.depots_empty),
                    action = stringResource(R.string.depots_refresh),
                    onAction = { onIntent(DepotsIntent.RefreshRequested) },
                    modifier = content,
                )
            }
        }
    }
}

@Composable
internal fun Title(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, modifier.semantics { heading() })
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.depots_loading)
    Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

/** Scrolls, so that large text stays reachable and pull to refresh still works around it. */
@Composable
private fun Message(
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center)
        if (action != null) {
            Button(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun DepotList(
    state: DepotsState,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SearchField(state.query, onIntent)
        state.error?.let { ErrorBanner(it, onRetry = { onIntent(DepotsIntent.RetryClicked) }) }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(DepotsIntent.RefreshRequested) },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (state.depots.isEmpty()) {
                Message(stringResource(R.string.depots_no_match), Modifier.fillMaxSize())
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.depots, key = Depot::code) { depot ->
                        DepotRow(depot, depot.code == state.selectingCode, onIntent)
                    }
                }
            }
        }
    }
}

/**
 * The field owns its text. Feeding it from the ViewModel's flow would lose characters while typing,
 * because the new state arrives after the next key press.
 */
@Composable
private fun SearchField(
    initialQuery: String,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textState = rememberTextFieldState(initialQuery)
    val currentOnIntent by rememberUpdatedState(onIntent)
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { currentOnIntent(DepotsIntent.SearchChanged(it)) }
    }
    OutlinedTextField(
        state = textState,
        modifier = modifier.fillMaxWidth().padding(horizontal = EasyPickTheme.spacing.medium),
        label = { Text(stringResource(R.string.depots_search)) },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
private fun ErrorBanner(
    error: AppError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth().padding(top = EasyPickTheme.spacing.small),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = EasyPickTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(error.messageRes()),
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.depots_retry)) }
        }
    }
}

@Composable
private fun DepotRow(
    depot: Depot,
    isSelecting: Boolean,
    onIntent: (DepotsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
    val onClick = dropUnlessResumed { onIntent(DepotsIntent.DepotClicked(depot.code)) }
    ListItem(
        onClick = onClick,
        modifier = modifier,
        supportingContent = { Text(stringResource(R.string.depots_code, depot.code)) },
        trailingContent = if (isSelecting) ({ CircularProgressIndicator() }) else null,
    ) { Text(depot.name) }
}

/** A feature never shows exception text: every error has its own sentence. */
@StringRes
internal fun AppError.messageRes(): Int =
    when (this) {
        AppError.Offline -> {
            R.string.depots_error_offline
        }

        AppError.Timeout -> {
            R.string.depots_error_timeout
        }

        AppError.ServerFailure -> {
            R.string.depots_error_server
        }

        is AppError.Api -> {
            when (code) {
                ApiErrorCode.DEPOT_CLOSED -> R.string.depots_error_closed
                ApiErrorCode.UNKNOWN -> R.string.depots_error_unknown
            }
        }

        is AppError.Unexpected -> {
            R.string.depots_error_unknown
        }
    }

/** One state per thing the screen can look like. Previews and screenshot tests both use them. */
internal object DepotsSamples {
    private val depots = persistentListOf(Depot("101", "North Gate"), Depot("210", "Harbour"))

    val loading = DepotsState()
    val content = DepotsState(depots = depots, totalCount = 2, isLoading = false)
    val noMatch = DepotsState(totalCount = 2, query = "zz", isLoading = false)
    val empty = DepotsState(isLoading = false)
    val staleContent = content.copy(error = AppError.Offline)
    val failed = DepotsState(isLoading = false, error = AppError.ServerFailure)
}

private class DepotsStateProvider : PreviewParameterProvider<DepotsState> {
    override val values =
        with(DepotsSamples) { sequenceOf(loading, content, noMatch, empty, staleContent, failed) }
}

@PreviewLightDark
@Composable
private fun DepotsScreenPreview(
    @PreviewParameter(DepotsStateProvider::class) state: DepotsState,
) {
    EasyPickTheme { DepotsScreen(state, onIntent = {}) }
}
