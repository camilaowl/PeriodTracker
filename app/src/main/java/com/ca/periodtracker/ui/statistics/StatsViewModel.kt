package com.ca.periodtracker.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.domain.model.Period
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.utils.CycleCalculator
import com.ca.periodtracker.core.domain.CurrentDateSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StatsViewModel(
    private val periods: CalendarRepository,
    private val dateSource: CurrentDateSource,
    private val calculator: CycleCalculator,
) : ViewModel() {
    private val retryCount = MutableStateFlow(0L)
    private val effectChannel = Channel<StatsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<StatsUiState> = retryCount
        .flatMapLatest {
            combine(periods.observePeriods(), dateSource.today) { records, today ->
                StatsUiState(
                    statistics = calculator.statistics(records),
                    currentCycleDay = records.filter { !it.startDate.isAfter(today) }
                        .maxByOrNull(Period::startDate)
                        ?.let { calculator.cycleDay(it.startDate, today).toLong() },
                )
            }.catch { emit(StatsUiState(periodHistoryFailed = true)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun onEvent(event: StatsEvent) {
        when (event) {
            is StatsEvent.OpenCycle -> viewModelScope.launch {
                effectChannel.send(StatsEffect.OpenCalendar(event.periodId))
            }
            StatsEvent.Retry -> retryCount.update { it + 1 }
        }
    }
}
