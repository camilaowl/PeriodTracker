package com.ca.domain.model

import com.ca.domain.utils.CycleConstants

data class CycleDefaults(
    val cycleLengthDays: Int = CycleConstants.cycleLengthDays,
    val periodLengthDays: Int = CycleConstants.periodLengthDays,
) {
    init {
        require(cycleLengthDays > 0)
        require(periodLengthDays in 1..cycleLengthDays)
    }
}