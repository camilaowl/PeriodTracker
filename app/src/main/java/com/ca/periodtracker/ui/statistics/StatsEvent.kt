package com.ca.periodtracker.ui.statistics

sealed interface StatsEvent {
    data class OpenCycle(val periodId: Long) : StatsEvent
    data object Retry : StatsEvent
}
