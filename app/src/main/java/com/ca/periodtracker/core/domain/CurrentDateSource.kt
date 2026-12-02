package com.ca.periodtracker.core.domain

import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class CurrentDateSource(private val currentDate: () -> LocalDate = LocalDate::now) {
    private val date = MutableStateFlow(currentDate())
    val today = date.asStateFlow()
    fun refresh() { date.value = currentDate() }
}
