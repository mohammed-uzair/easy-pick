package com.mohammeduzair.easypick.feature.settings

import androidx.annotation.StringRes
import androidx.activity.compose.LocalActivity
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.ProductGroup
import java.time.format.DateTimeFormatter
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
    val locale = LocalConfiguration.current.locales[0]
    val date =
        remember(state.salesDate, locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(state.salesDate)
        }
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
    val textState = rememberTextFieldState(state.depotText)
    val currentOnIntent by rememberUpdatedState(onIntent)
    var hadFocus by remember { mutableStateOf(false) }
    val activity = LocalActivity.current
    val storedCode by rememberUpdatedState(state.depotCode)
    // Changing tabs removes the field without taking its focus first.
    DisposableEffect(textState) {
        onDispose {
            val text = textState.text.toString()
            // A rotation is not leaving: half a code must not become the depot.
            if (activity?.isChangingConfigurations != true && text != storedCode) {
                currentOnIntent(SettingsIntent.DepotEntered(text))
            }
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { currentOnIntent(SettingsIntent.DepotTyped(it)) }
    }
    SideEffect(state.depotCode, state.depotResets) {
        textState.setTextAndPlaceCursorAtEnd(state.depotText)
    }
    OutlinedTextField(
        state = textState,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = EasyPickTheme.spacing.medium)
                .onFocusChanged { focus ->
                    if (hadFocus && !focus.isFocused) {
                        currentOnIntent(SettingsIntent.DepotEntered(textState.text.toString()))
                    }
                    hadFocus = focus.isFocused
                },
        readOnly = state.isSavingWorkDay,
        label = { Text(stringResource(R.string.settings_depot_code)) },
        supportingText = {
            val help = if (state.isDepotInvalid) R.string.settings_depot_error else R.string.settings_depot_help
            Text(stringResource(help))
        },
        isError = state.isDepotInvalid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { performDefaultAction ->
            currentOnIntent(SettingsIntent.DepotEntered(textState.text.toString()))
            performDefaultAction()
        },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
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
