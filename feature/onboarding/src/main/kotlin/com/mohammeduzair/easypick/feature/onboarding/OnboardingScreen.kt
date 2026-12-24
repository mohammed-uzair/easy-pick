package com.mohammeduzair.easypick.feature.onboarding

import androidx.activity.compose.ReportDrawn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.PrimaryButton
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.readableWidth
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import kotlinx.coroutines.launch

@Composable
internal fun OnboardingRoute(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReportDrawn()
    val pagerState = rememberPagerState { OnboardingPage.entries.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OnboardingEffect.ShowPage -> scope.launch { pagerState.animateScrollToPage(effect.page) }
        }
    }
    OnboardingScreen(state, viewModel::onIntent, modifier, pagerState)
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState(initialPage = state.page) { OnboardingPage.entries.size },
) {
    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).readableWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SkipRow(state, onIntent)
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
                Page(OnboardingPage.entries[index])
            }
            PageIndicator(state.page)
            PrimaryButton(
                text = stringResource(if (state.isLastPage) R.string.onboarding_done else R.string.onboarding_next),
                onClick = {
                    onIntent(if (state.isLastPage) OnboardingIntent.DoneClicked else OnboardingIntent.NextClicked)
                },
                modifier = Modifier.fillMaxWidth().padding(EasyPickTheme.spacing.medium),
                isBusy = state.isFinishing,
            )
        }
    }
}

/** Keeps its height on the last page, where there is nothing left to skip. */
@Composable
private fun SkipRow(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = EasyPickTheme.spacing.touchTarget)
                .padding(horizontal = EasyPickTheme.spacing.small),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (!state.isLastPage) {
            TextButton(onClick = { onIntent(OnboardingIntent.SkipClicked) }) {
                Text(stringResource(R.string.onboarding_skip))
            }
        }
    }
}

@Composable
private fun Page(
    page: OnboardingPage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(EasyPickTheme.spacing.large),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The text says the same, so the picture is not read out.
        Icon(painterResource(page.image), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = stringResource(page.title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(page.message),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** The current page is a longer mark, so colour is not the only signal. */
@Composable
private fun PageIndicator(
    current: Int,
    modifier: Modifier = Modifier,
) {
    val page = formattedNumber(current + 1)
    val description = stringResource(R.string.onboarding_page, page, formattedNumber(OnboardingPage.entries.size))
    Row(
        modifier =
            modifier.semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        OnboardingPage.entries.indices.forEach { index ->
            val selected = index == current
            val color =
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Box(
                Modifier
                    .size(
                        width = if (selected) EasyPickTheme.spacing.large else EasyPickTheme.spacing.small,
                        height = EasyPickTheme.spacing.small,
                    ).background(color, CircleShape),
            )
        }
    }
}

private class OnboardingStateProvider : PreviewParameterProvider<OnboardingState> {
    override val values = with(OnboardingSamples) { sequenceOf(first, scan, offline, last, finishing) }
}

@PreviewLightDark
@Composable
private fun OnboardingScreenPreview(
    @PreviewParameter(OnboardingStateProvider::class) state: OnboardingState,
) {
    EasyPickTheme { OnboardingScreen(state, onIntent = {}) }
}
