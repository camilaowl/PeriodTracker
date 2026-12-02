package com.ca.periodtracker.feature.stats.presentation

sealed interface StatsEvent {
    data class OpenCycle(val periodId: Long) : StatsEvent
    data object Retry : StatsEvent
}
