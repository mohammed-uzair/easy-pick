package com.mohammeduzair.easypick.feature.picking

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.mohammeduzair.easypick.core.designsystem.DialogText
import com.mohammeduzair.easypick.core.designsystem.EasyPickDialog
import com.mohammeduzair.easypick.core.designsystem.announcedTitle
import com.mohammeduzair.easypick.core.designsystem.formattedNumber

@Composable
internal fun ProductsDialogBox(
    dialog: ProductsDialog,
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismiss = { onIntent(ProductsIntent.DialogDismissed) }
    when (dialog) {
        ProductsDialog.NothingPicked -> {
            EasyPickDialog(
                text =
                    DialogText(
                        title = stringResource(R.string.products_nothing_title),
                        message = stringResource(R.string.products_nothing_message),
                        confirmLabel = stringResource(R.string.products_ok),
                    ),
                onConfirm = dismiss,
                onDismiss = dismiss,
                modifier = modifier,
            )
        }

        is ProductsDialog.ConfirmFinish -> {
            EasyPickDialog(
                text =
                    DialogText(
                        title = stringResource(R.string.products_finish),
                        message =
                            pluralStringResource(
                                R.plurals.products_open_items,
                                dialog.openCount,
                                formattedNumber(dialog.openCount),
                            ),
                        confirmLabel = stringResource(R.string.products_finish_anyway),
                        dismissLabel = stringResource(R.string.products_cancel),
                    ),
                onConfirm = { onIntent(ProductsIntent.FinishConfirmed) },
                onDismiss = dismiss,
                modifier = modifier,
            )
        }

        ProductsDialog.ConfirmLeave -> {
            LeaveDialog(onIntent, modifier)
        }

        ProductsDialog.ConfirmDiscard -> {
            EasyPickDialog(
                text =
                    DialogText(
                        title = stringResource(R.string.products_discard_title),
                        message = stringResource(R.string.products_discard_message),
                        confirmLabel = stringResource(R.string.products_discard),
                        dismissLabel = stringResource(R.string.products_cancel),
                    ),
                onConfirm = { onIntent(ProductsIntent.DiscardClicked) },
                onDismiss = dismiss,
                modifier = modifier,
            )
        }
    }
}

/** Three choices, which [EasyPickDialog] has no room for. */
@Composable
private fun LeaveDialog(
    onIntent: (ProductsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.products_leave_title)
    AlertDialog(
        onDismissRequest = { onIntent(ProductsIntent.DialogDismissed) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { onIntent(ProductsIntent.KeepAndLeaveClicked) }) {
                    Text(stringResource(R.string.products_keep_and_leave))
                }
                TextButton(onClick = { onIntent(ProductsIntent.DiscardClicked) }) {
                    Text(stringResource(R.string.products_discard))
                }
                TextButton(onClick = { onIntent(ProductsIntent.DialogDismissed) }) {
                    Text(stringResource(R.string.products_cancel))
                }
            }
        },
        modifier = modifier.announcedTitle(title),
        title = { Text(title) },
        text = { Text(stringResource(R.string.products_leave_message)) },
    )
}
