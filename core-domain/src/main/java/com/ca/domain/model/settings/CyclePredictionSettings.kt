package com.ca.domain.model.settings

import com.ca.domain.utils.CycleConstants

data class CyclePredictionSettings(
    val averageMenstruationDuration: Int = CycleConstants.PERIOD_LENGTH_DAYS,
    val useSmartPredictionForPeriodDuration: Boolean = true,
    val averageCycleDuration: Int = CycleConstants.CYCLE_LENGTH_DAYS,
    val useSmartPredictionForCycleDuration: Boolean = true,
    val averageLutealPhase: Int = CycleConstants.LUTEAL_LENGTH_DAYS,
    val useSmartPredictionForLutealPhase: Boolean = true,
)
