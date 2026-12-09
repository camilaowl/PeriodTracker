package com.ca.domain.model

data class CycleStatistics(
    val averageCycleLengthDays: Int?,
    val averagePeriodLengthDays: Int?,
    val cycleSampleCount: Int,
    val periodSampleCount: Int,
)