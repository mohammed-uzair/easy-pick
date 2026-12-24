package com.mohammeduzair.easypick.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.formattedNumber

@Composable
internal fun HomeContent(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
    ) {
        state.continueRoute?.let { ContinueCard(it, onIntent) }
        ProgressSection(state)
        if (state.waitingCount > 0 || state.failedCount > 0) SyncCard(state, onIntent)
        HomeShortcut.entries.forEach { ShortcutButton(it, onIntent) }
    }
}

@Composable
private fun ContinueCard(
    number: Int,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = dropUnlessResumed { onIntent(HomeIntent.ContinueClicked(number)) },
        modifier = modifier.fillMaxWidth().heightIn(min = EasyPickTheme.spacing.touchTarget),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
    ) {
        Text(
            text = stringResource(R.string.home_continue, formattedId(number)),
            modifier = Modifier.padding(EasyPickTheme.spacing.large),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun ProgressSection(
    state: HomeState,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        val text =
            when {
                state.isLoading -> {
                    stringResource(R.string.home_loading)
                }

                state.totalCount == 0 -> {
                    stringResource(R.string.home_no_routes)
                }

                else -> {
                    val served = formattedNumber(state.servedCount)
                    stringResource(R.string.home_served, served, formattedNumber(state.totalCount))
                }
            }
        Text(
            text = text,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMedium,
        )
        if (state.isLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else if (state.totalCount > 0) {
            val progress = state.servedCount.toFloat() / state.totalCount
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SyncCard(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = dropUnlessResumed { onIntent(HomeIntent.ShortcutClicked(HomeShortcut.ROUTES)) },
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = EasyPickTheme.spacing.touchTarget)
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(EasyPickTheme.spacing.medium)) {
            if (state.waitingCount > 0) {
                Text(stringResource(R.string.home_waiting), style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(
                        R.plurals.home_waiting_routes,
                        state.waitingCount,
                        formattedNumber(state.waitingCount),
                    ),
                )
            }
            if (state.failedCount > 0) {
                Text(
                    text =
                        pluralStringResource(
                            R.plurals.home_failed_routes,
                            state.failedCount,
                            formattedNumber(state.failedCount),
                        ),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ShortcutButton(
    shortcut: HomeShortcut,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label =
        when (shortcut) {
            HomeShortcut.ROUTES -> R.string.home_routes
            HomeShortcut.STATISTICS -> R.string.home_statistics
            HomeShortcut.SETTINGS -> R.string.home_settings
        }
    OutlinedButton(
        onClick = dropUnlessResumed { onIntent(HomeIntent.ShortcutClicked(shortcut)) },
        modifier = modifier.fillMaxWidth().heightIn(min = EasyPickTheme.spacing.touchTarget),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}
