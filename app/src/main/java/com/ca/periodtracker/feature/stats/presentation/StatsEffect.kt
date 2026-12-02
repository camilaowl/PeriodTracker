package com.ca.periodtracker.feature.stats.presentation

sealed interface StatsEffect {
    data class OpenCalendar(val periodId: Long) : StatsEffect
}
