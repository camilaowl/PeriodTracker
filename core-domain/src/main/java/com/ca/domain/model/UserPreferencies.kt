package com.ca.domain.model

data class UserPreferencies(
    val averageMenstruationDuration: Int = 5,
    val averageCycleDuration: Int = 28,
    val averageLutealPhase: Int = 14,
)
