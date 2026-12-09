package com.ca.domain.model

import com.ca.periodtracker.core.domain.CycleStatus
import java.time.LocalDate

data class CalendarDayInfo(
    val date: LocalDate,
    val cycleDay: Long?,
    val actualPeriod: Period?,
    val status: CycleStatus?,
    val predictedPeriod: Boolean,
    val estimatedFertile: Boolean,
    val estimatedOvulation: Boolean,
    val predictedStart: Boolean,
    val uncertain: Boolean,
)