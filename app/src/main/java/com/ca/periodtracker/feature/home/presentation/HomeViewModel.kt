package com.ca.periodtracker.feature.home.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.*
import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.core.model.UserSettings
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeDateInput(val periodId: Long, val date: LocalDate, val error: PeriodValidationError? = null)
data class HomeUiState(
    val history: List<PeriodRecord> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val prediction: CyclePrediction? = null,
    val cycleDay: Long? = null,
    val status: CycleStatus? = null,
    val progress: Float = 0f,
    val activePeriod: PeriodRecord? = null,
    val ongoingDays: Long? = null,
    val input: HomeDateInput? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val saving: Boolean = false,
    val notice: Int? = null,
)

sealed interface HomeEvent {
    data object OpenAction : HomeEvent
    data class SelectDate(val date: LocalDate) : HomeEvent
    data object Confirm : HomeEvent
    data object Dismiss : HomeEvent
    data object Retry : HomeEvent
}

class HomeViewModel(
    private val periods: PeriodRepository,
    private val settings: SettingsRepository,
    private val dateSource: CurrentDateSource,
    private val saved: SavedStateHandle,
    private val calculator: CycleCalculator = CycleCalculator(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState(today = dateSource.today.value, input = restoreInput()))
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    init { observe() }

    private fun observe() {
        job?.cancel()
        mutableState.update { it.copy(loading = true, loadFailed = false) }
        job = viewModelScope.launch {
            combine(periods.observePeriods(), settings.observeSettings(), dateSource.today) { records, configuration, today ->
                Triple(records, configuration, today)
            }.catch { mutableState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { (records, configuration, today) ->
                    val prediction = calculator.predict(records, configuration, today)
                    val ongoing = records.firstOrNull(PeriodRecord::isOngoing)
                    mutableState.update { it.copy(
                        history = records, today = today, prediction = prediction,
                        cycleDay = calculator.cycleDay(records, today),
                        status = calculator.dayInfo(records, prediction, today, today).status,
                        progress = calculator.progress(records, configuration, today), activePeriod = ongoing,
                        ongoingDays = ongoing?.let { period -> calculator.duration(period, today) },
                        loading = false, loadFailed = false,
                    ) }
                }
        }
    }

    fun onEvent(event: HomeEvent) {
        if (state.value.saving) return
        when (event) {
            HomeEvent.OpenAction -> if (!state.value.loading && !state.value.loadFailed) {
                mutableState.update { it.copy(notice = null) }
                setInput(HomeDateInput(state.value.activePeriod?.id ?: 0L, state.value.today))
            }
            is HomeEvent.SelectDate -> state.value.input?.let { setInput(it.copy(date = event.date, error = null)) }
            HomeEvent.Dismiss -> setInput(null)
            HomeEvent.Confirm -> save()
            HomeEvent.Retry -> observe()
        }
    }

    private fun save() {
        val input = state.value.input ?: return
        val candidate = if (input.periodId == 0L) PeriodRecord(startDate = input.date) else {
            val existing = state.value.history.find { it.id == input.periodId }
            if (existing == null) { mutableState.update { it.copy(notice = R.string.record_unavailable) }; return }
            existing.copy(endDate = input.date)
        }
        val validation = PeriodRecordValidator { dateSource.today.value }.validate(candidate, state.value.history)
        if (validation is PeriodValidationResult.Invalid) { setInput(input.copy(error = validation.error)); return }
        mutableState.update { it.copy(saving = true, notice = null) }
        viewModelScope.launch {
            try {
                periods.save(candidate)
                setInput(null)
                mutableState.update { it.copy(notice = R.string.period_saved) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (invalid: InvalidPeriodRecordException) { setInput(input.copy(error = invalid.validationError))
            } catch (_: Exception) { mutableState.update { it.copy(notice = R.string.operation_failed) }
            } finally { mutableState.update { it.copy(saving = false) } }
        }
    }

    private fun setInput(input: HomeDateInput?) {
        saved["home.date"] = input?.date?.toString()
        saved["home.period"] = input?.periodId
        saved["home.error"] = input?.error?.name
        mutableState.update { it.copy(input = input) }
    }

    private fun restoreInput(): HomeDateInput? = saved.get<String>("home.date")?.let {
        HomeDateInput(saved["home.period"] ?: 0L, LocalDate.parse(it), saved.get<String>("home.error")?.let(PeriodValidationError::valueOf))
    }
}
