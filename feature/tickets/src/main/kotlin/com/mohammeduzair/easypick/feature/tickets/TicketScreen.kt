package com.mohammeduzair.easypick.feature.tickets

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.DialogText
import com.mohammeduzair.easypick.core.designsystem.EasyPickDialog
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import kotlinx.coroutines.launch

@Composable
internal fun TicketRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TicketViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val contentResolver = LocalContext.current.contentResolver
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICTURES)) { uris ->
            uris.forEach { contentResolver.keepReadAccess(it) }
            viewModel.onIntent(TicketIntent.PicturesPicked(uris.map { it.toString() }))
        }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            TicketEffect.Close -> {
                onClose()
            }

            // Launched: showSnackbar suspends until the message is gone, and the next effect must not wait.
            TicketEffect.PictureLimitReached -> {
                scope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.ticket_picture_limit))
                }
            }
        }
    }
    TicketScreen(
        state = state,
        onIntent = viewModel::onIntent,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        actions =
            TicketActions(
                onBack = dropUnlessResumed { onClose() },
                onPickPictures = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            ),
    )
}

/** The picker's grant ends with the process, and the draft outlives it. */
private fun ContentResolver.keepReadAccess(uri: Uri) {
    // Not every picker offers a lasting grant. The picture can still be sent while the app stays alive.
    runCatching { takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
}

@Composable
internal fun TicketScreen(
    state: TicketState,
    onIntent: (TicketIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    actions: TicketActions = TicketActions(),
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(
                title = stringResource(R.string.ticket_title),
                onBack = actions.onBack,
                backDescription = stringResource(R.string.ticket_back),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        TicketForm(
            state = state,
            onIntent = onIntent,
            onPickPictures = actions.onPickPictures,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
        )
    }
    state.ticketNumber?.let { number ->
        EasyPickDialog(
            text =
                DialogText(
                    stringResource(R.string.ticket_created_title),
                    stringResource(R.string.ticket_created_message, number),
                    stringResource(R.string.ticket_done),
                    null,
                ),
            onConfirm = { onIntent(TicketIntent.DoneClicked) },
            onDismiss = { onIntent(TicketIntent.DoneClicked) },
        )
    }
}

private class TicketStateProvider : PreviewParameterProvider<TicketState> {
    override val values =
        with(TicketSamples) { sequenceOf(empty, filled, full, sending, failed, created) }
}

@PreviewLightDark
@Composable
private fun TicketScreenPreview(
    @PreviewParameter(TicketStateProvider::class) state: TicketState,
) {
    EasyPickTheme { TicketScreen(state, onIntent = {}) }
}
