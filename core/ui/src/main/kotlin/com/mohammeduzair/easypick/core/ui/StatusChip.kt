package com.mohammeduzair.easypick.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.StatusStyle
import com.mohammeduzair.easypick.core.model.PickStatus
import com.mohammeduzair.easypick.core.model.RouteStatus

@Composable
fun StatusChip(
    status: RouteStatus,
    modifier: Modifier = Modifier,
) {
    val colors = EasyPickTheme.status
    when (status) {
        RouteStatus.NOT_SERVED -> Chip(colors.open, R.string.status_open, modifier)
        RouteStatus.SERVING -> Chip(colors.inProgress, R.string.status_in_progress, modifier)
        RouteStatus.PARTIALLY_SERVED -> Chip(colors.partial, R.string.status_partial, modifier)
        RouteStatus.SERVED -> Chip(colors.done, R.string.status_done, modifier)
    }
}

@Composable
fun StatusChip(
    status: PickStatus,
    modifier: Modifier = Modifier,
) {
    val colors = EasyPickTheme.status
    when (status) {
        PickStatus.NOT_PICKED -> Chip(colors.open, R.string.status_open, modifier)
        PickStatus.PARTIALLY_PICKED -> Chip(colors.partial, R.string.status_partial, modifier)
        PickStatus.PICKED -> Chip(colors.done, R.string.status_done, modifier)
    }
}

@Composable
private fun Chip(
    style: StatusStyle,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.small,
        color = style.container,
        contentColor = style.content,
    ) {
        Row(
            modifier =
                Modifier.padding(
                    horizontal = EasyPickTheme.spacing.small,
                    vertical = EasyPickTheme.spacing.extraSmall,
                ),
            horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The text says the same, so the icon is not read out.
            Icon(painterResource(style.icon), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@PreviewLightDark
@Composable
private fun StatusChipPreview() {
    EasyPickTheme {
        Surface {
            Column {
                RouteStatus.entries.forEach { StatusChip(it) }
                PickStatus.entries.forEach { StatusChip(it) }
            }
        }
    }
}
