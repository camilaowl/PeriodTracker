package com.ca.domain.model

data class CurrentCycle(
    val period: Period,
    val dayNumber: Int,
    val phase: CyclePhase,
)