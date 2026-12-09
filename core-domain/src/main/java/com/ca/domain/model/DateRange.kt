package com.ca.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DateRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
) {
    init {
        require(!endDate.isBefore(startDate))
    }

    val durationDays: Int
        get() = ChronoUnit.DAYS
            .between(startDate, endDate)
            .toInt() + 1

    operator fun contains(date: LocalDate): Boolean =
        !date.isBefore(startDate) &&
                !date.isAfter(endDate)
}