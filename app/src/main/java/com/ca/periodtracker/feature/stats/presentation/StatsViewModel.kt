package com.ca.periodtracker.feature.stats.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.core.domain.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class StatsUiState(
    val statistics: CycleStatistics = CycleStatistics(),
    val currentCycleDay: Long? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
)
sealed interface StatsEvent {
    data class OpenCycle(val periodId: Long) : StatsEvent
    data object Retry : StatsEvent
}
sealed interface StatsEffect { data class OpenCalendar(val periodId: Long) : StatsEffect }

class StatsViewModel(
    private val periods: PeriodRepository,
    private val dateSource: CurrentDateSource,
    private val calculator: CycleCalculator = CycleCalculator(),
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
                StatsUiState(calculator.statistics(records), calculator.cycleDay(records, today), loading = false)
            }.catch { mutableState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { mutableState.value = it }
        }
    }
}
