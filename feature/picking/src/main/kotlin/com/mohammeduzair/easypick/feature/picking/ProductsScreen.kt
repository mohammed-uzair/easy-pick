package com.mohammeduzair.easypick.feature.picking

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.designsystem.LoadingState
import com.mohammeduzair.easypick.core.designsystem.MessageState
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import com.mohammeduzair.easypick.core.ui.FilterActions
import com.mohammeduzair.easypick.core.ui.FilterOptions
import com.mohammeduzair.easypick.core.ui.FilterSheet
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.resolve
import com.mohammeduzair.easypick.core.ui.toUiText
import kotlinx.coroutines.launch

@Composable
internal fun ProductsRoute(
    viewModel: ProductsViewModel,
    onOpenPick: (Int) -> Unit,
    onOpenScanner: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    SideEffect(locale) { viewModel.onIntent(ProductsIntent.LanguageChanged(locale)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ProductsEffect.OpenPick -> {
                onOpenPick(effect.productNumber)
            }

            ProductsEffect.OpenScanner -> {
                onOpenScanner()
            }

            // A toast, because the message has to survive this screen.
            is ProductsEffect.Close -> {
                effect.message?.let {
                    Toast.makeText(context.applicationContext, it.resolve(resources), Toast.LENGTH_LONG).show()
                }
                onClose()
            }

            // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
            is ProductsEffect.ShowMessage -> {
                scope.launch { snackbarHostState.showSnackbar(effect.message.resolve(resources)) }
            }
        }
    }
    // Only when leaving needs a question or has to wait, so that predictive back works otherwise.
    BackHandler(enabled = state.needsLeaveConfirmation || state.isBusy) {
        viewModel.onIntent(ProductsIntent.BackClicked)
    }
    ProductsScreen(state, viewModel::onIntent, modifier, snackbarHostState)
}

@Composable
internal fun ProductsScreen(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(
                title = stringResource(R.string.products_title, formattedId(state.routeNumber)),
                onBack = dropUnlessResumed { onIntent(ProductsIntent.BackClicked) },
                backDescription = stringResource(R.string.products_back),
            )
        },
        bottomBar = {
            if (state.totalCount > 0 && state.submission == null) FinishBar(state.isBusy, onIntent)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val content =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ProductsBody(state, onIntent, content)
    }
    state.dialog?.let { ProductsDialogBox(it, onIntent) }
    if (state.isFilterOpen) ProductsFilterSheet(state, onIntent)
}

/** What fills the screen below the top bar. Products win over an error. */
@Composable
private fun ProductsBody(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    when {
        state.isLoading -> {
            LoadingState(stringResource(R.string.products_loading), modifier)
        }

        state.totalCount > 0 -> {
            ProductsContent(state, onIntent, modifier)
        }

        error != null -> {
            MessageState(
                title = stringResource(R.string.products_failed_title),
                message = error.toUiText().asString(),
                modifier = modifier,
                actionLabel = stringResource(R.string.products_retry),
                onAction = { onIntent(ProductsIntent.RefreshRequested) },
            )
        }

        else -> {
            MessageState(
                title = stringResource(R.string.products_empty_title),
                message = stringResource(R.string.products_empty_message),
                modifier = modifier,
                actionLabel = stringResource(R.string.products_refresh),
                onAction = { onIntent(ProductsIntent.RefreshRequested) },
            )
        }
    }
}

@Composable
private fun ProductsFilterSheet(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterSheet(
        filter = state.filter,
        options = FilterOptions.PRODUCTS,
        resultCount = state.products.size,
        actions =
            FilterActions(
                onChange = { onIntent(ProductsIntent.FilterChanged(it)) },
                onReset = { onIntent(ProductsIntent.FilterChanged(ListFilter())) },
                onDismiss = { onIntent(ProductsIntent.DialogDismissed) },
            ),
        modifier = modifier,
    )
}

private class ProductsStateProvider : PreviewParameterProvider<ProductsState> {
    override val values =
        with(ProductsSamples) {
            sequenceOf(loading, content, noMatch, empty, offline, failed, waiting, notSent, nothingPicked)
        }
}

@PreviewLightDark
@Composable
private fun ProductsScreenPreview(
    @PreviewParameter(ProductsStateProvider::class) state: ProductsState,
) {
    EasyPickTheme { ProductsScreen(state, onIntent = {}) }
}
