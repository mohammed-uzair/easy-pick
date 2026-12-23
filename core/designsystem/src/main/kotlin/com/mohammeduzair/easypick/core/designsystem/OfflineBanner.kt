package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** A strip above content that is shown from local data. */
@Composable
fun OfflineBanner(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = EasyPickTheme.spacing.touchTarget)
                    .padding(start = EasyPickTheme.spacing.medium, end = EasyPickTheme.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
            // The default primary colour is too close to this container in the dark theme.
            TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun OfflineBannerPreview() {
    EasyPickTheme { OfflineBanner(text = "You are offline", actionLabel = "Retry", onAction = {}) }
}
