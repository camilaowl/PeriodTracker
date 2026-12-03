package com.ca.periodtracker.ui.home

import java.time.LocalDate

sealed interface HomeEvent {
    data object PeriodStarts : HomeEvent
    data object PeriodEnds : HomeEvent
}
