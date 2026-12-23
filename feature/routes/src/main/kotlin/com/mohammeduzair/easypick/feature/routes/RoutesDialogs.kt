package com.mohammeduzair.easypick.feature.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mohammeduzair.easypick.core.designsystem.DialogText
import com.mohammeduzair.easypick.core.designsystem.EasyPickDialog
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.ui.FilterActions
import com.mohammeduzair.easypick.core.ui.FilterOptions
import com.mohammeduzair.easypick.core.ui.FilterSheet

/** What lies over the screen: the open dialog and the filter sheet. */
@Composable
internal fun RoutesOverlays(
    state: RoutesState,
    onIntent: (RoutesIntent) -> Unit,
) {
    state.dialog?.let { RoutesDialogBox(it, onIntent) }
    if (state.isFilterOpen) {
        FilterSheet(
            filter = state.filter,
            options = FilterOptions.ROUTES,
            resultCount = state.routes.size,
            actions =
                FilterActions(
                    onChange = { onIntent(RoutesIntent.FilterChanged(it)) },
                    onReset = { onIntent(RoutesIntent.FilterChanged(ListFilter())) },
                    onDismiss = { onIntent(RoutesIntent.DialogDismissed) },
                ),
        )
    }
}

@Composable
private fun RoutesDialogBox(
    dialog: RoutesDialog,
    onIntent: (RoutesIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismiss = { onIntent(RoutesIntent.DialogDismissed) }
    EasyPickDialog(
        text = dialog.text(),
        onConfirm = {
            if (dialog is RoutesDialog.ConfirmClaim) {
                onIntent(RoutesIntent.ClaimConfirmed(dialog.number))
            } else {
                dismiss()
            }
        },
        onDismiss = dismiss,
        modifier = modifier,
    )
}

@Composable
@ReadOnlyComposable
private fun RoutesDialog.text(): DialogText {
    val route = number.toString()
    return when (this) {
        is RoutesDialog.ConfirmClaim -> {
            DialogText(
                title = stringResource(R.string.routes_claim_title),
                message = stringResource(R.string.routes_claim_message, route),
                confirmLabel = stringResource(R.string.routes_claim_confirm),
                dismissLabel = stringResource(R.string.routes_cancel),
            )
        }

        is RoutesDialog.AlreadyServed -> {
            DialogText(
                title = stringResource(R.string.routes_served_title),
                message = stringResource(R.string.routes_served_message, route),
                confirmLabel = stringResource(R.string.routes_ok),
            )
        }

        is RoutesDialog.LockedByOther -> {
            DialogText(
                title = stringResource(R.string.routes_locked_title),
                message = stringResource(R.string.routes_locked_message, route),
                confirmLabel = stringResource(R.string.routes_ok),
            )
        }
    }
}
