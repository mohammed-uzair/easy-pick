package com.mohammeduzair.easypick.feature.routes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.CountDisplay
import com.mohammeduzair.easypick.core.designsystem.CurvedHeader
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.FilterButton
import com.mohammeduzair.easypick.core.designsystem.MessageState
import com.mohammeduzair.easypick.core.designsystem.OfflineBanner
import com.mohammeduzair.easypick.core.designsystem.SearchActions
import com.mohammeduzair.easypick.core.designsystem.SearchField
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.ui.SearchInputButtons
import com.mohammeduzair.easypick.core.ui.StatusChip
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.toUiText

private const val HEADER_HEIGHT = 0.16f

/** The header, the search and the routes of a day that has some. */
@Composable
internal fun RoutesContent(
    state: RoutesState,
    onIntent: (RoutesIntent) -> Unit,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Counts(state.servedCount, state.servingCount, topInset)
        SearchRow(state, onIntent)
        state.error?.let { error ->
            OfflineBanner(
                text = error.toUiText().asString(),
                actionLabel = stringResource(R.string.routes_retry),
                onAction = { onIntent(RoutesIntent.RetryClicked) },
            )
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(RoutesIntent.RefreshRequested) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (state.routes.isEmpty()) {
                MessageState(
                    title = stringResource(R.string.routes_no_match_title),
                    message = stringResource(R.string.routes_no_match_message),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.routes, key = { it.number }) { route ->
                        RouteRow(route, isClaiming = route.number == state.claimingRoute, onIntent = onIntent)
                    }
                }
            }
        }
    }
}

@Composable
private fun Counts(
    served: Int,
    serving: Int,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.routes_title)
    CurvedHeader(HEADER_HEIGHT, modifier) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = topInset)
                    .semantics {
                        heading()
                        contentDescription = title
                    },
        ) {
            CountDisplay(stringResource(R.string.routes_served), served, Modifier.weight(1f))
            CountDisplay(stringResource(R.string.routes_serving), serving, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SearchRow(
    state: RoutesState,
    onIntent: (RoutesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val filter = state.filter
    val onScan =
        dropUnlessResumed {
            focus.clearFocus()
            onIntent(RoutesIntent.ScanClicked)
        }
    Row(
        modifier = modifier.padding(horizontal = EasyPickTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        SearchField(
            query = state.query,
            actions =
                SearchActions(
                    onQueryChange = { onIntent(RoutesIntent.SearchChanged(it)) },
                    onSubmit = { focus.clearFocus() },
                ),
            label = stringResource(R.string.routes_search),
            modifier = Modifier.weight(1f),
            trailing = { SearchInputButtons(onScan = onScan, onSpeak = { onIntent(RoutesIntent.Spoken(it)) }) },
        )
        FilterButton(
            activeCount = filter.categories.size + filter.types.size + if (filter.customerOnly) 1 else 0,
            onClick = { onIntent(RoutesIntent.FilterClicked) },
            contentDescription = stringResource(R.string.routes_filter),
        )
    }
}

@Composable
private fun RouteRow(
    route: RouteItem,
    isClaiming: Boolean,
    onIntent: (RoutesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
    val onClick = dropUnlessResumed { onIntent(RoutesIntent.RouteClicked(route.number)) }
    val claiming = stringResource(R.string.routes_claiming)
    ListItem(
        onClick = onClick,
        modifier = modifier,
        supportingContent = { RouteStatusLine(route) },
        trailingContent =
            if (isClaiming) {
                { CircularProgressIndicator(Modifier.semantics { contentDescription = claiming }) }
            } else {
                null
            },
    ) {
        Text(stringResource(R.string.routes_row, formattedId(route.number), route.name))
    }
}

/** Below the name, so that neither is cut off at large text sizes. */
@Composable
private fun RouteStatusLine(
    route: RouteItem,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(top = EasyPickTheme.spacing.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip(route.status)
        when (route.submission) {
            SubmissionState.PENDING -> {
                Text(stringResource(R.string.routes_waiting_to_sync), style = MaterialTheme.typography.bodyMedium)
            }

            SubmissionState.FAILED -> {
                Text(
                    stringResource(R.string.routes_sync_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            null -> {
                Unit
            }
        }
    }
}
