package com.ca.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Cycle(
    val period: Period,
    val nextPeriodStart: LocalDate
) {
    init {
        require(nextPeriodStart.isAfter(period.startDate))
        require(period.endDate != null)
        require(nextPeriodStart.isAfter(period.endDate))
    }

    val startDate: LocalDate
        get() = period.startDate

    val endDate: LocalDate
        get() = nextPeriodStart.minusDays(1)

    val lengthDays: Int
        get() = ChronoUnit.DAYS
            .between(startDate, nextPeriodStart)
            .toInt()
}
