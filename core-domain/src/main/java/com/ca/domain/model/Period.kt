package com.ca.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Period(
    val id: Long = 0,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
) {
    val isOngoing: Boolean
        get() = endDate == null

    val bleedingDays: Int?
        get() = endDate?.let { ChronoUnit.DAYS.between(startDate, it).toInt() + 1 }
}
