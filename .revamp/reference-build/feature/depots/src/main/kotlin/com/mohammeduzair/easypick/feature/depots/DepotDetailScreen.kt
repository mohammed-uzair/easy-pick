package com.mohammeduzair.easypick.feature.depots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme

@Composable
internal fun DepotDetailScreen(
    state: DepotDetailState,
    onIntent: (DepotDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Title(state.name) }) },
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(EasyPickTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
        ) {
            Text(stringResource(R.string.depots_code, state.code))
            Button(onClick = dropUnlessResumed { onIntent(DepotDetailIntent.ActionsClicked) }) {
                Text(stringResource(R.string.depots_actions))
            }
        }
    }
}

@Composable
internal fun DepotActionsSheet(
    code: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(EasyPickTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
    ) {
        Title(stringResource(R.string.depots_actions_title, code))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.depots_close))
        }
    }
}

@PreviewLightDark
@Composable
private fun DepotDetailScreenPreview() {
    EasyPickTheme { DepotDetailScreen(DepotDetailState("101", "North Gate"), onIntent = {}) }
}

@PreviewLightDark
@Composable
private fun DepotActionsSheetPreview() {
    EasyPickTheme { Surface { DepotActionsSheet("101", onClose = {}) } }
}
