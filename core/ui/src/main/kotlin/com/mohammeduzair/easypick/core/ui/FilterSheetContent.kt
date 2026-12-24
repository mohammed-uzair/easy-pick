package com.mohammeduzair.easypick.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.PrimaryButton
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.designsystem.R as DesignR

/** The inside of [FilterSheet], on its own for the catalogue, previews and tests. */
@Composable
internal fun FilterSheetContent(
    filter: ListFilter,
    options: FilterOptions,
    resultCount: Int,
    actions: FilterActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        Heading(R.string.filter_title)
        SortChoices(filter, options, actions.onChange)
        FacetChoices(filter, actions.onChange)
        CustomerSwitch(filter.customerOnly, onChange = { actions.onChange(filter.copy(customerOnly = it)) })
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = actions.onReset,
                modifier = Modifier.heightIn(min = EasyPickTheme.spacing.touchTarget),
            ) {
                Text(stringResource(R.string.filter_reset))
            }
            PrimaryButton(
                text =
                    pluralStringResource(
                        R.plurals.filter_show_results,
                        resultCount,
                        formattedNumber(resultCount),
                    ),
                onClick = actions.onDismiss,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun SortChoices(
    filter: ListFilter,
    options: FilterOptions,
    onChange: (ListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        Heading(R.string.filter_sort_by)
        Choices {
            SortField.entries.forEach { field ->
                Choice(
                    field.label(options),
                    filter.sortField == field,
                    onClick = { onChange(filter.copy(sortField = field)) },
                )
            }
        }
        Choices {
            Choice(
                R.string.filter_ascending,
                !filter.descending,
                onClick = { onChange(filter.copy(descending = false)) },
            )
            Choice(
                R.string.filter_descending,
                filter.descending,
                onClick = { onChange(filter.copy(descending = true)) },
            )
        }
    }
}

@Composable
private fun FacetChoices(
    filter: ListFilter,
    onChange: (ListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        Heading(R.string.filter_category)
        Choices {
            Category.entries.forEach { category ->
                Choice(category.label(), category in filter.categories, onClick = {
                    onChange(filter.copy(categories = filter.categories.toggle(category)))
                })
            }
        }
        Heading(R.string.filter_type)
        Choices {
            ProductType.entries.forEach { type ->
                Choice(type.label(), type in filter.types, onClick = {
                    onChange(filter.copy(types = filter.types.toggle(type)))
                })
            }
        }
    }
}

@Composable
private fun Heading(
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(text),
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun Choices(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // A chip keeps its look and gets the larger target around it.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides EasyPickTheme.spacing.touchTarget) {
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) { content() }
    }
}

@Composable
private fun Choice(
    @StringRes label: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        modifier = modifier,
        // Colour alone is not a signal, so a chosen chip also gets a tick.
        leadingIcon =
            if (selected) {
                {
                    Icon(
                        painterResource(DesignR.drawable.ic_status_done),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            } else {
                null
            },
    )
}

@Composable
private fun CustomerSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = EasyPickTheme.spacing.touchTarget)
                .toggleable(value = checked, onValueChange = onChange, role = Role.Switch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.filter_customer_only), Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item

@PreviewLightDark
@Composable
private fun FilterSheetContentPreview() {
    EasyPickTheme {
        Surface {
            FilterSheetContent(
                filter = ListFilter(categories = setOf(Category.Dairy), customerOnly = true),
                options = FilterOptions.ROUTES,
                resultCount = 12,
                actions = FilterActions({}, {}, {}),
            )
        }
    }
}
