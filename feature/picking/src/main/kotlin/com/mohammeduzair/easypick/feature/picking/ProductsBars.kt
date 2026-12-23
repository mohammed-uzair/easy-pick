package com.mohammeduzair.easypick.feature.picking

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.PrimaryButton
import com.mohammeduzair.easypick.core.domain.SubmissionState
import com.mohammeduzair.easypick.core.ui.asString
import com.mohammeduzair.easypick.core.ui.toUiText

@Composable
internal fun FinishBar(
    isBusy: Boolean,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryButton(
        text = stringResource(R.string.products_finish),
        onClick = { onIntent(ProductsIntent.FinishClicked) },
        modifier =
            modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = EasyPickTheme.spacing.medium, vertical = EasyPickTheme.spacing.small),
        isBusy = isBusy,
    )
}

/** Where a submitted route stands. Nothing while it was not submitted. */
@Composable
internal fun SubmissionBanner(
    state: ProductsState,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val submission = state.submission ?: return
    val failed = submission == SubmissionState.FAILED
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (failed) scheme.errorContainer else scheme.secondaryContainer,
    ) {
        Column(
            modifier =
                Modifier.padding(
                    horizontal = EasyPickTheme.spacing.medium,
                    vertical = EasyPickTheme.spacing.small,
                ),
            verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.extraSmall),
        ) {
            Text(
                text = stringResource(if (failed) R.string.products_not_sent else R.string.products_waiting_to_sync),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
            )
            if (failed) {
                state.submissionError?.let { Text(it.toUiText().asString()) }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small, Alignment.End),
                ) {
                    BannerButton(R.string.products_discard, onClick = { onIntent(ProductsIntent.DiscardRequested) })
                    BannerButton(R.string.products_try_again, onClick = { onIntent(ProductsIntent.TryAgainClicked) })
                }
            }
        }
    }
}

@Composable
private fun BannerButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = EasyPickTheme.spacing.touchTarget)) {
        // The default primary colour is too close to the container in the dark theme.
        Text(stringResource(label), color = MaterialTheme.colorScheme.onErrorContainer)
    }
}
