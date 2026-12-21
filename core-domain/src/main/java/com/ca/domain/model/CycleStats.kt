package com.ca.domain.model

data class CycleStatistics(
    val averageCycleLengthDays: Int? = null,
    val averagePeriodLengthDays: Int? = null,
    val cycleSampleCount: Int = 0,
    val periodSampleCount: Int = 0,
    val completedCycles: List<Cycle> = emptyList(),
    val currentCycle: Cycle? = null
)