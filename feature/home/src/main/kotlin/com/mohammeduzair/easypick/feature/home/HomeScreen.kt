package com.mohammeduzair.easypick.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammeduzair.easypick.core.designsystem.CurvedHeader
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.OfflineBanner
import com.mohammeduzair.easypick.core.designsystem.formattedDate
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.readableWidth
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.toUiText
import java.time.format.FormatStyle

private const val HEADER_HEIGHT = 0.22f

@Composable
internal fun HomeRoute(
    onOpenProducts: (Int) -> Unit,
    onOpen: (HomeShortcut) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportDrawnWhen { !state.isLoading && (state.totalCount > 0 || state.error != null) }
    // Resuming covers the first start as well.
    LifecycleResumeEffect(Unit) {
        viewModel.onIntent(HomeIntent.ScreenResumed)
        onPauseOrDispose {}
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.OpenProducts -> onOpenProducts(effect.number)
            is HomeEffect.Open -> onOpen(effect.shortcut)
        }
    }
    HomeScreen(state, viewModel::onIntent, modifier)
}

@Composable
internal fun HomeScreen(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Header(state)
            val sides = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            Column(sides.readableWidth()) {
                state.error?.let { error ->
                    OfflineBanner(
                        text = error.toUiText().asString(),
                        actionLabel = stringResource(R.string.home_retry),
                        onAction = { onIntent(HomeIntent.RetryClicked) },
                    )
                }
                HomeContent(state, onIntent)
            }
        }
    }
}

@Composable
private fun Header(
    state: HomeState,
    modifier: Modifier = Modifier,
) {
    CurvedHeader(heightFraction = HEADER_HEIGHT, modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.home_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            // Nothing is known before the settings are read.
            if (state.depotCode.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.home_depot, formattedId(state.depotCode)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = formattedDate(state.date, FormatStyle.FULL),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private class HomeStateProvider : PreviewParameterProvider<HomeState> {
    override val values =
        with(HomeSamples) { sequenceOf(loading, content, continuing, waiting, offline, empty) }
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview(
    @PreviewParameter(HomeStateProvider::class) state: HomeState,
) {
    EasyPickTheme { HomeScreen(state, onIntent = {}) }
}
