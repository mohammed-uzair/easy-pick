package com.mohammeduzair.easypick.feature.settings

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.ui.ComponentCatalogue
import com.mohammeduzair.easypick.core.ui.FeedbackPlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lets the catalogue play the real feedback. */
@HiltViewModel
internal class CatalogueViewModel
    @Inject
    constructor(
        private val feedback: FeedbackPlayer,
    ) : ViewModel() {
        fun playPositive() {
            viewModelScope.launch { feedback.positive() }
        }

        fun playNegative() {
            viewModelScope.launch { feedback.negative() }
        }
    }

@Composable
internal fun CatalogueScreen(
    onBack: () -> Unit,
    onPositiveFeedback: () -> Unit,
    onNegativeFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(
                title = stringResource(R.string.settings_components),
                onBack = onBack,
                backDescription = stringResource(R.string.settings_back),
            )
        },
    ) { innerPadding ->
        ComponentCatalogue(
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            onPositiveFeedback = onPositiveFeedback,
            onNegativeFeedback = onNegativeFeedback,
        )
    }
}

@PreviewLightDark
@Composable
private fun CatalogueScreenPreview() {
    EasyPickTheme { CatalogueScreen(onBack = {}, onPositiveFeedback = {}, onNegativeFeedback = {}) }
}
