package com.mohammeduzair.easypick.core.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme

/**
 * The scan and voice buttons at the end of a search field. The voice button is left out on a device
 * that can't take speech.
 */
@Composable
fun SearchInputButtons(
    onScan: () -> Unit,
    onSpoken: (String) -> Unit,
    modifier: Modifier = Modifier,
    speech: SpeechInput = rememberSpeechInput(onSpoken),
) {
    Row(modifier) {
        IconButton(onClick = onScan, modifier = Modifier.size(EasyPickTheme.spacing.touchTarget)) {
            Icon(painterResource(R.drawable.ic_scan), stringResource(R.string.search_scan))
        }
        if (speech.isAvailable) {
            IconButton(onClick = speech.start, modifier = Modifier.size(EasyPickTheme.spacing.touchTarget)) {
                Icon(painterResource(R.drawable.ic_mic), stringResource(R.string.search_speak))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SearchInputButtonsPreview() {
    EasyPickTheme {
        Surface { SearchInputButtons(onScan = {}, onSpoken = {}, speech = SpeechInput(isAvailable = true) {}) }
    }
}
