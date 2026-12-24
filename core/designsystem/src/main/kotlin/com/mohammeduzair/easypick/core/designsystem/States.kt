package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** Fills the space below the top bar while there is nothing to show yet. */
@Composable
fun LoadingState(
    text: String,
    modifier: Modifier = Modifier,
) {
    CenteredColumn(modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        CircularProgressIndicator()
        Text(text, textAlign = TextAlign.Center)
    }
}

/** An error or an empty result, with one optional action such as retry. */
@Composable
fun MessageState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    CenteredColumn(modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (actionLabel != null) PrimaryButton(text = actionLabel, onClick = onAction)
    }
}

// Scrolls, so that large text stays reachable.
@Composable
private fun CenteredColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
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
        content()
    }
}

@PreviewLightDark
@Composable
private fun LoadingStatePreview() {
    EasyPickTheme { LoadingState(text = "Loading") }
}

@PreviewLightDark
@Composable
private fun MessageStatePreview() {
    EasyPickTheme { MessageState(title = "No connection", message = "Check the network.", actionLabel = "Retry") }
}
