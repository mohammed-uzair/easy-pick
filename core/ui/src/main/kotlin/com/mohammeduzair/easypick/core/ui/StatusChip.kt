package com.mohammeduzair.easypick.core.ui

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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
    val style =
        when (status) {
            RouteStatus.NOT_SERVED -> colors.open
            RouteStatus.SERVING -> colors.inProgress
            RouteStatus.PARTIALLY_SERVED -> colors.partial
            RouteStatus.SERVED -> colors.done
        }
    Chip(style, statusLabel(status), modifier)
}

@Composable
fun StatusChip(
    status: PickStatus,
    modifier: Modifier = Modifier,
) {
    val colors = EasyPickTheme.status
    val style =
        when (status) {
            PickStatus.NOT_PICKED -> colors.open
            PickStatus.PARTIALLY_PICKED -> colors.partial
            PickStatus.PICKED -> colors.done
        }
    Chip(style, statusLabel(status), modifier)
}

/** The words on the chip, for a row that reads itself out as one sentence. */
@Composable
@ReadOnlyComposable
fun statusLabel(status: RouteStatus): String =
    stringResource(
        when (status) {
            RouteStatus.NOT_SERVED -> R.string.status_open
            RouteStatus.SERVING -> R.string.status_in_progress
            RouteStatus.PARTIALLY_SERVED -> R.string.status_partial
            RouteStatus.SERVED -> R.string.status_done
        },
    )

/** The words on the chip, for a row that reads itself out as one sentence. */
@Composable
@ReadOnlyComposable
fun statusLabel(status: PickStatus): String =
    stringResource(
        when (status) {
            PickStatus.NOT_PICKED -> R.string.status_open
            PickStatus.PARTIALLY_PICKED -> R.string.status_partial
            PickStatus.PICKED -> R.string.status_done
        },
    )

@Composable
private fun Chip(
    style: StatusStyle,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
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
            Text(label, style = MaterialTheme.typography.labelLarge)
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
