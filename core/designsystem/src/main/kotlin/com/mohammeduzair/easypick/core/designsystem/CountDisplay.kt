package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** A large number above its label, read out as one item. */
@Composable
fun CountDisplay(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(formattedNumber(count), style = MaterialTheme.typography.headlineMedium.tabular())
        Text(label, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@PreviewLightDark
@Composable
private fun CountDisplayPreview() {
    EasyPickTheme { CountDisplay(label = "Open", count = 128) }
}
