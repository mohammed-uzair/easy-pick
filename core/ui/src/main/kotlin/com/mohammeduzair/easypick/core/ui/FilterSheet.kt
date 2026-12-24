package com.mohammeduzair.easypick.core.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    ModalBottomSheet(
        onDismissRequest = actions.onDismiss,
        modifier = modifier,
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
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}
