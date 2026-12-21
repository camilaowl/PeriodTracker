package com.ca.periodtracker.ui.statistics

sealed interface StatsEffect {
    data class OpenCalendar(val periodId: Long) : StatsEffect
}
