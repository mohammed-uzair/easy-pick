package com.mohammeduzair.easypick.core.designsystem

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** @param onDismiss called by the dismiss button, the back gesture and a tap outside. */
@Composable
fun EasyPickDialog(
    text: DialogText,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(text.confirmLabel) } },
        modifier = modifier.announcedTitle(text.title),
        dismissButton =
            text.dismissLabel?.let { label -> { TextButton(onClick = onDismiss) { Text(label) } } },
        title = { Text(text.title) },
        text = { Text(text.message) },
    )
}

@PreviewLightDark
@Composable
private fun EasyPickDialogPreview() {
    EasyPickTheme {
        EasyPickDialog(
            text = DialogText("Discard changes?", "Your changes are not saved.", "Discard", "Cancel"),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
