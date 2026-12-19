package com.ca.utils

import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class CurrentDateSource(
    private val currentDate: () -> LocalDate = LocalDate::now
) {
    private val _today = MutableStateFlow(currentDate())
    val today = _today.asStateFlow()

    fun refresh() { _today.value = currentDate() }
}
