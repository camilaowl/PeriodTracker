package com.ca.periodtracker.feature.home.presentation

import java.time.LocalDate

sealed interface HomeEvent {
    data object OpenAction : HomeEvent
    data class SelectDate(val date: LocalDate) : HomeEvent
    data object Confirm : HomeEvent
    data object Dismiss : HomeEvent
    data object Retry : HomeEvent
}
