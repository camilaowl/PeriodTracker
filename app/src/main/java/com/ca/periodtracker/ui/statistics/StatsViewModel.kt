package com.ca.periodtracker.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.core.domain.*
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.model.Period
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.feature.stats.presentation.StatsEffect
import com.ca.periodtracker.feature.stats.presentation.StatsEvent
import com.ca.periodtracker.feature.stats.presentation.StatsUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StatsViewModel(
    private val periods: CalendarRepository,
    private val dateSource: CurrentDateSource,
    private val calculator: CycleCalculator,
) : ViewModel() {
    private val mutableState = MutableStateFlow(StatsUiState())
    val state = mutableState.asStateFlow()
    private val effectChannel = Channel<StatsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()
    private var job: Job? = null
    init { observe() }
    fun onEvent(event: StatsEvent) {
        when (event) {
            is StatsEvent.OpenCycle -> viewModelScope.launch { effectChannel.send(StatsEffect.OpenCalendar(event.periodId)) }
            StatsEvent.Retry -> observe()
        }
    }
    private fun observe() {
        job?.cancel()
        mutableState.update { it.copy(loading = true, loadFailed = false) }
        job = viewModelScope.launch {
            combine(periods.observePeriods(), dateSource.today) { records, today ->
                StatsUiState(
                    calculator.statistics(records),
                    records.filter { !it.startDate.isAfter(today) }
                        .maxByOrNull(Period::startDate)
                        ?.let { calculator.cycleDay(it.startDate, today).toLong() },
                    loading = false
                )
            }.catch { mutableState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { mutableState.value = it }
        }
    }
}
