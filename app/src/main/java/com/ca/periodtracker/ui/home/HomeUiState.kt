package com.ca.periodtracker.ui.home

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CyclePrediction
import java.time.LocalDate


data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val currentCycle: CurrentCycle? = null,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    val prediction: CyclePrediction? = null,
    val cycleDay: Int? = null,
)
