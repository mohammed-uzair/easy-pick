package com.mohammeduzair.easypick.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme

@Composable
internal fun SectionTitle(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(title),
        modifier =
            modifier
                .padding(
                    start = EasyPickTheme.spacing.medium,
                    end = EasyPickTheme.spacing.medium,
                    top = EasyPickTheme.spacing.large,
                    bottom = EasyPickTheme.spacing.small,
                ).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleMedium,
    )
}

/**
 * One choice among a few, all visible.
 *
 * @param options each value with the string that names it.
 */
@Composable
internal fun <T> ChoiceRow(
    @StringRes title: Int,
    options: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = EasyPickTheme.spacing.medium)) {
        Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
        ) {
            options.forEach { (option, label) ->
                FilterChip(
                    // One of a set, which a chip alone would read as a check box.
                    modifier = Modifier.semantics { role = Role.RadioButton },
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(stringResource(label)) },
                )
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    @StringRes title: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @StringRes explanation: Int? = null,
) {
    // The switch already shows the state, so a row that is on looks like any other.
    val plain = ListItemDefaults.colors()
    ListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors =
            ListItemDefaults.colors(
                selectedContainerColor = plain.containerColor,
                selectedContentColor = plain.contentColor,
                selectedSupportingContentColor = plain.supportingContentColor,
            ),
        supportingContent = explanation?.let { { Text(stringResource(it)) } },
        // The row is the control, so the switch only shows its state.
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) { Text(stringResource(title)) }
}
