package com.ca.periodtracker.ui.statistics

import com.ca.domain.model.CycleStatistics

data class StatsUiState(
    val statistics: CycleStatistics = CycleStatistics(),
    val currentCycleDay: Long? = null,
    val periodHistoryFailed: Boolean = false,
)
