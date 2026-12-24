package com.mohammeduzair.easypick.feature.picking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.FilterButton
import com.mohammeduzair.easypick.core.designsystem.MessageState
import com.mohammeduzair.easypick.core.designsystem.OfflineBanner
import com.mohammeduzair.easypick.core.designsystem.SearchActions
import com.mohammeduzair.easypick.core.designsystem.SearchField
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.designsystem.spokenRow
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.ui.QuantityText
import com.mohammeduzair.easypick.core.ui.SearchInputButtons
import com.mohammeduzair.easypick.core.ui.StatusChip
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.quantityDescription
import com.mohammeduzair.easypick.core.ui.statusLabel
import com.mohammeduzair.easypick.core.ui.toUiText

/** The header, the search and the products of a route that has some. */
@Composable
internal fun ProductsContent(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ProgressHeader(state)
        SubmissionBanner(state, onIntent)
        SearchRow(state, onIntent)
        state.error?.let { error ->
            OfflineBanner(
                text = error.toUiText().asString(),
                actionLabel = stringResource(R.string.products_retry),
                onAction = { onIntent(ProductsIntent.RefreshRequested) },
            )
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(ProductsIntent.RefreshRequested) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (state.products.isEmpty()) {
                MessageState(
                    title = stringResource(R.string.products_no_match_title),
                    message = stringResource(R.string.products_no_match_message),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.products, key = { it.number }) { product -> ProductRow(product, onIntent) }
                }
            }
        }
    }
}

@Composable
private fun ProgressHeader(
    state: ProductsState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = EasyPickTheme.spacing.medium, vertical = EasyPickTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        Text(
            text = state.routeName,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        LinearProgressIndicator(
            progress = { if (state.totalCount == 0) 0f else state.pickedCount.toFloat() / state.totalCount },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text =
                stringResource(
                    R.string.products_progress,
                    formattedNumber(state.pickedCount),
                    formattedNumber(state.totalCount),
                ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun SearchRow(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val filter = state.filter
    val onScan =
        dropUnlessResumed {
            focus.clearFocus()
            onIntent(ProductsIntent.ScanClicked)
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
                    onQueryChange = { onIntent(ProductsIntent.SearchChanged(it)) },
                    onSubmit = {
                        focus.clearFocus()
                        onIntent(ProductsIntent.SearchSubmitted)
                    },
                ),
            label = stringResource(R.string.products_search),
            modifier = Modifier.weight(1f),
            // Spoken words are always search text here.
            trailing = {
                SearchInputButtons(onScan = onScan, onSpeak = { onIntent(ProductsIntent.SearchChanged(it)) })
            },
        )
        FilterButton(
            activeCount = filter.categories.size + filter.types.size + if (filter.customerOnly) 1 else 0,
            onClick = { onIntent(ProductsIntent.FilterClicked) },
            contentDescription = stringResource(R.string.products_filter),
        )
    }
}

@Composable
private fun ProductRow(
    product: ProductItem,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
    val onClick = dropUnlessResumed { onIntent(ProductsIntent.ProductClicked(product.number)) }
    // The row is read as one sentence, so what it shows is left out of the semantics.
    ListItem(
        onClick = onClick,
        modifier = modifier.spokenRow(spokenProduct(product)),
        supportingContent = { ProductDetails(product, Modifier.clearAndSetSemantics {}) },
    ) {
        Text(
            text = stringResource(R.string.products_row, formattedId(product.number), product.name),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun spokenProduct(product: ProductItem): String =
    stringResource(
        R.string.products_row_spoken,
        formattedId(product.number),
        product.name,
        statusLabel(product.status),
        quantityDescription(product.truckStock),
        quantityDescription(product.freshLoad),
        quantityDescription(product.totalStock),
    )

/** Below the name and wrapping, so that nothing is cut off at large text sizes. */
@Composable
private fun ProductDetails(
    product: ProductItem,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.padding(top = EasyPickTheme.spacing.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip(product.status)
        LabelledQuantity(stringResource(R.string.products_truck), product.truckStock)
        LabelledQuantity(stringResource(R.string.products_fresh), product.freshLoad)
        LabelledQuantity(stringResource(R.string.products_total), product.totalStock)
    }
}

@Composable
private fun LabelledQuantity(
    label: String,
    quantity: Quantity,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.extraSmall)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        QuantityText(quantity, style = MaterialTheme.typography.titleSmall)
    }
}
