package com.mohammeduzair.easypick.core.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mohammeduzair.easypick.core.designsystem.SheetDragHandle
import com.mohammeduzair.easypick.core.designsystem.announcedTitle
import com.mohammeduzair.easypick.core.model.ListFilter

/** Changes apply at once, so the list behind the sheet and [resultCount] follow every tap. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    filter: ListFilter,
    options: FilterOptions,
    resultCount: Int,
    actions: FilterActions,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.filter_title)
    ModalBottomSheet(
        onDismissRequest = actions.onDismiss,
        modifier = modifier,
        dragHandle = { SheetDragHandle() },
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
    ) {
        FilterSheetContent(
            filter = filter,
            options = options,
            resultCount = resultCount,
            actions = actions,
            modifier = Modifier.announcedTitle(title).verticalScroll(rememberScrollState()),
        )
    }
}
