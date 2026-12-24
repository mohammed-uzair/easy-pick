package com.mohammeduzair.easypick.feature.tickets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.formattedNumber

@Composable
internal fun TicketPictures(
    state: TicketState,
    onIntent: (TicketIntent) -> Unit,
    onPickPictures: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
    ) {
        OutlinedButton(
            onClick = onPickPictures,
            modifier = Modifier.heightIn(min = EasyPickTheme.spacing.touchTarget),
            enabled = state.canAddPictures,
        ) {
            Text(stringResource(R.string.ticket_attach))
        }
        Text(
            text =
                stringResource(
                    R.string.ticket_picture_count,
                    formattedNumber(state.pictures.size),
                    formattedNumber(MAX_PICTURES),
                ),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (state.pictures.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
                verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small),
            ) {
                state.pictures.forEachIndexed { index, address ->
                    key(address) {
                        Thumbnail(
                            address = address,
                            position = index + 1,
                            enabled = !state.isSending,
                            onRemove = { onIntent(TicketIntent.PictureRemoved(address)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Thumbnail(
    address: String,
    position: Int,
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(EasyPickTheme.spacing.touchTarget * 2)) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxSize(),
        ) {
            AsyncImage(
                model = address,
                contentDescription = stringResource(R.string.ticket_picture, formattedNumber(position)),
                contentScale = ContentScale.Crop,
            )
        }
        FilledTonalIconButton(
            onClick = onRemove,
            modifier = Modifier.align(Alignment.TopEnd),
            enabled = enabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ticket_close),
                contentDescription = stringResource(R.string.ticket_remove_picture, formattedNumber(position)),
            )
        }
    }
}
