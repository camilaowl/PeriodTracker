package com.ca.domain.model

import com.ca.domain.utils.CycleConstants

data class CycleDefaults(
    val cycleLengthDays: Int = CycleConstants.CYCLE_LENGTH_DAYS,
    val periodLengthDays: Int = CycleConstants.PERIOD_LENGTH_DAYS,
) {
    init {
        require(cycleLengthDays > 0)
        require(periodLengthDays in 1..cycleLengthDays)
    }
}