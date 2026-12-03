package com.ca.periodtracker.feature.stats.presentation

import com.ca.periodtracker.core.domain.CycleStatistics

data class StatsUiState(
    val statistics: CycleStatistics = CycleStatistics(),
    val currentCycleDay: Long? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
)
