package com.mohammeduzair.easypick.feature.settings

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedDate
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.domain.asciiDigits
import com.mohammeduzair.easypick.core.model.ProductGroup
import java.time.format.FormatStyle

// Customer is a filter of the product list, not a group a picker works in.
private val ROUTE_GROUPS =
    listOf(
        null,
        ProductGroup.BAKERY,
        ProductGroup.POULTRY,
        ProductGroup.DAIRY,
        ProductGroup.IPNC,
        ProductGroup.NON_IPNC,
    )

@Composable
internal fun WorkSetupSection(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        SectionTitle(R.string.settings_work_setup)
        SalesDateRow(state, onIntent)
        DepotField(state, onIntent)
        ChoiceRow(
            title = R.string.settings_route_group,
            options = ROUTE_GROUPS.map { it to it.label() },
            selected = state.routeGroup,
            onSelect = { onIntent(SettingsIntent.RouteGroupSelected(it)) },
        )
    }
}

@Composable
private fun SalesDateRow(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = formattedDate(state.salesDate, FormatStyle.MEDIUM)
    ListItem(
        onClick = { onIntent(SettingsIntent.SalesDateClicked) },
        modifier = modifier,
        enabled = !state.isSavingWorkDay,
        supportingContent = { Text(date) },
    ) { Text(stringResource(R.string.settings_sales_date)) }
}

/**
 * The code is taken when the keyboard's done key is pressed, or the field or the screen is left, not while
 * typing.
 */
@Composable
private fun DepotField(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Shown in the digits of the app language. The ViewModel reads any digits.
    val shownCode = formattedId(state.depotText)
    val textState = rememberTextFieldState(shownCode)
    val currentOnIntent by rememberUpdatedState(onIntent)
    var hadFocus by remember { mutableStateOf(false) }
    val activity = LocalActivity.current
    val storedCode by rememberUpdatedState(state.depotCode)
    // Changing tabs removes the field without taking its focus first.
    DisposableEffect(textState) {
        onDispose {
            val text = textState.text.toString()
            // A rotation is not leaving: half a code must not become the depot.
            if (activity?.isChangingConfigurations != true && text.asciiDigits() != storedCode) {
                currentOnIntent(SettingsIntent.DepotEntered(text))
            }
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { currentOnIntent(SettingsIntent.DepotTyped(it)) }
    }
    SideEffect(state.depotCode, state.depotResets) {
        textState.setTextAndPlaceCursorAtEnd(shownCode)
    }
    val supportingText = depotSupportingText(state.isDepotInvalid)
    OutlinedTextField(
        state = textState,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = EasyPickTheme.spacing.medium)
                // Otherwise the field is only read as invalid, without saying what is wrong.
                .semantics { if (state.isDepotInvalid) error(supportingText) }
                .onFocusChanged { focus ->
                    if (hadFocus && !focus.isFocused) {
                        currentOnIntent(SettingsIntent.DepotEntered(textState.text.toString()))
                    }
                    hadFocus = focus.isFocused
                },
        readOnly = state.isSavingWorkDay,
        label = { Text(stringResource(R.string.settings_depot_code)) },
        supportingText = { Text(supportingText) },
        isError = state.isDepotInvalid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { performDefaultAction ->
            currentOnIntent(SettingsIntent.DepotEntered(textState.text.toString()))
            performDefaultAction()
        },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
private fun depotSupportingText(isInvalid: Boolean): String =
    if (isInvalid) {
        stringResource(
            R.string.settings_depot_error,
            formattedNumber(MIN_DEPOT_DIGITS),
            formattedNumber(MAX_DEPOT_DIGITS),
        )
    } else {
        stringResource(R.string.settings_depot_help, formattedId(DEPOT_WITH_DATA))
    }

@StringRes
private fun ProductGroup?.label(): Int =
    when (this) {
        null -> R.string.settings_group_none
        ProductGroup.BAKERY -> R.string.settings_group_bakery
        ProductGroup.POULTRY -> R.string.settings_group_poultry
        ProductGroup.DAIRY -> R.string.settings_group_dairy
        ProductGroup.IPNC -> R.string.settings_group_ipnc
        ProductGroup.NON_IPNC -> R.string.settings_group_non_ipnc
        ProductGroup.CUSTOMER -> R.string.settings_group_customer
    }
