package com.mohammeduzair.easypick.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.PrimaryButton
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.Quantity
import com.mohammeduzair.easypick.core.model.RouteStatus

private const val SAMPLE_RESULTS = 12

/** Every shared component of this module on one page. The buttons let the caller try the feedback. */
@Composable
fun ComponentCatalogue(
    modifier: Modifier = Modifier,
    onPositiveFeedback: () -> Unit = {},
    onNegativeFeedback: () -> Unit = {},
) {
    var filter by remember { mutableStateOf(ListFilter()) }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
    ) {
        Section(R.string.catalogue_status) {
            RouteStatus.entries.forEach { StatusChip(it) }
        }
        Section(R.string.catalogue_pick_status) {
            PickStatus.entries.forEach { StatusChip(it) }
        }
        Section(R.string.catalogue_quantity) {
            QuantityText(Quantity(crates = 4, pieces = 15))
            QuantityText(Quantity(crates = 128, pieces = 0))
        }
        Section(R.string.catalogue_errors) {
            listOf(AppError.Offline, AppError.ServerFailure, AppError.Api(ApiErrorCode.ROUTE_LOCKED)).forEach {
                Text(it.toUiText().asString())
            }
        }
        Section(R.string.catalogue_feedback) {
            PrimaryButton(stringResource(R.string.catalogue_positive), onClick = onPositiveFeedback)
            PrimaryButton(stringResource(R.string.catalogue_negative), onClick = onNegativeFeedback)
        }
        FilterSheetContent(
            filter = filter,
            options = FilterOptions.PRODUCTS,
            resultCount = SAMPLE_RESULTS,
            actions =
                FilterActions(
                    onChange = { filter = it },
                    onReset = { filter = ListFilter() },
                    onDismiss = {},
                ),
        )
    }
}

@Composable
private fun Section(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        Text(
            text = stringResource(title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
        ) {
            content()
        }
    }
}

@PreviewLightDark
@Composable
private fun ComponentCataloguePreview() {
    EasyPickTheme { Surface { ComponentCatalogue() } }
}
