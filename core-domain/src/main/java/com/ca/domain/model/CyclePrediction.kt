package com.ca.domain.model

import java.time.LocalDate

data class CyclePrediction(
    val expectedPeriod: DateRange,
    val estimatedOvulationDate: LocalDate?,
    val estimatedFertileWindow: DateRange?,
    val cycleLengthUsed: Int,
    val periodLengthUsed: Int,
)