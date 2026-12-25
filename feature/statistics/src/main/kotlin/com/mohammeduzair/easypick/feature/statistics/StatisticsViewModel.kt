package com.mohammeduzair.easypick.feature.statistics

import androidx.lifecycle.viewModelScope
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.domain.StatisticsRepository
import com.mohammeduzair.easypick.core.model.StatisticsRange
import com.mohammeduzair.easypick.core.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.todayIn
import java.time.LocalDate
import javax.inject.Inject
import kotlin.time.Clock

@HiltViewModel
internal class StatisticsViewModel
    @Inject
    constructor(
        private val repository: StatisticsRepository,
        private val clock: Clock,
        private val zone: TimeZone,
    ) : MviViewModel<StatisticsState, StatisticsIntent, Nothing>() {
        private val mutableState = MutableStateFlow(StatisticsState(today = today()))
        override val state: StateFlow<StatisticsState> = mutableState.asStateFlow()

        private var request: Job? = null

        init {
            load(mutableState.value.range)
        }

        override fun onIntent(intent: StatisticsIntent) {
            when (intent) {
                is StatisticsIntent.LastDaysClicked -> {
                    show(StatisticsRange.LastDays(intent.days))
                }

                StatisticsIntent.CustomClicked -> {
                    mutableState.update { it.copy(today = today(), isPickingDates = true) }
                }

                is StatisticsIntent.DatesPicked -> {
                    mutableState.update { it.copy(isPickingDates = false) }
                    show(intent.range)
                }

                StatisticsIntent.DatePickerDismissed -> {
                    mutableState.update { it.copy(isPickingDates = false) }
                }

                StatisticsIntent.RetryClicked, StatisticsIntent.ScreenResumed -> {
                    if (!mutableState.value.isLoading) load(mutableState.value.range)
                }
            }
        }

        private fun today(): LocalDate = clock.todayIn(zone).toJavaLocalDate()

        private fun show(range: StatisticsRange) {
            val current = mutableState.value
            // The range on screen is loaded or loading already, unless it failed.
            if (range == current.range && current.error == null) return
            load(range)
        }

        private fun load(range: StatisticsRange) {
            // Only the answer for the range chosen last counts.
            request?.cancel()
            mutableState.update { it.copy(range = range, isLoading = true, error = null) }
            request =
                viewModelScope.launch {
                    val outcome = repository.papersSaved(range)
                    mutableState.update {
                        when (outcome) {
                            is Outcome.Success -> {
                                it.copy(
                                    total = outcome.value.total,
                                    days = outcome.value.days.toImmutableList(),
                                    isLoading = false,
                                )
                            }

                            is Outcome.Failure -> {
                                it.copy(isLoading = false, error = outcome.error)
                            }
                        }
                    }
                }
        }
    }
