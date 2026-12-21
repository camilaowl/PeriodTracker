package com.ca.periodtracker.ui.home


sealed interface HomeEvent {
    data object PeriodStarts : HomeEvent
    data object PeriodEnds : HomeEvent
}
