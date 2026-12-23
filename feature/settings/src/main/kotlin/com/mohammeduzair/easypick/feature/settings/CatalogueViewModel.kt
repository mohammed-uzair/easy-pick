package com.mohammeduzair.easypick.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
