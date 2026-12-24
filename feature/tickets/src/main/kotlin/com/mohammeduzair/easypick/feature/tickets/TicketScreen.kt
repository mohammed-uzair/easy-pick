package com.mohammeduzair.easypick.feature.tickets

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
import androidx.compose.ui.platform.LocalConfiguration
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
import com.mohammeduzair.easypick.core.designsystem.formattedId
import com.mohammeduzair.easypick.core.designsystem.formattedNumber
import com.mohammeduzair.easypick.core.mvi.CollectEffects
import kotlinx.coroutines.launch
import java.util.Locale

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
    val pictureLimit = formattedNumber(MAX_PICTURES)
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_PICTURES)) { uris ->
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
                    snackbarHostState.showSnackbar(resources.getString(R.string.ticket_picture_limit, pictureLimit))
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
                    stringResource(
                        R.string.ticket_created_message,
                        shownTicketNumber(number, LocalConfiguration.current.locales[0]),
                    ),
                    stringResource(R.string.ticket_done),
                    null,
                ),
            onConfirm = { onIntent(TicketIntent.DoneClicked) },
            onDismiss = { onIntent(TicketIntent.DoneClicked) },
        )
    }
}

/** The ticket number in the digits of [locale], with its parts kept in order inside right-to-left text. */
internal fun shownTicketNumber(
    number: String,
    locale: Locale,
): String {
    val shown = formattedId(number, locale)
    // Other digits than 0 to 9 reorder around a hyphen unless left-to-right marks hold it.
    return if (shown == number) number else shown.replace("-", "\u200E-\u200E")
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
