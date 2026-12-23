package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** @param isBusy shows progress next to the text and ignores taps, without greying the button out. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
) {
    Button(
        onClick = { if (!isBusy) onClick() },
        modifier = modifier.heightIn(min = EasyPickTheme.spacing.touchTarget),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                color = LocalContentColor.current,
                strokeWidth = EasyPickTheme.spacing.extraSmall / 2,
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@PreviewLightDark
@Composable
private fun PrimaryButtonPreview() {
    EasyPickTheme { PrimaryButton(text = "Continue", onClick = {}, isBusy = true) }
}
