package com.ca.periodtracker.feature.cycletracking.presentation

import com.ca.periodtracker.feature.cycletracking.domain.CycleInsights
import com.ca.periodtracker.feature.cycletracking.domain.DateWindow
import com.ca.periodtracker.feature.cycletracking.domain.ObservedCycleVariation
import java.time.LocalDate

data class CycleInsightsUiState(
    val averageCycleDays: Int?,
    val sampleCount: Int,
    val estimatedNextPeriod: LocalDate?,
    val estimatedOvulation: LocalDate?,
    val possibleFertileWindow: DateWindow?,
    val observedVariation: ObservedCycleVariation?,
    val emptyMessage: InsightCopy?,
    val warnings: List<InsightCopy>,
    val nextPeriodLabel: InsightCopy = InsightCopy.EstimatedNextPeriod,
    val ovulationLabel: InsightCopy = InsightCopy.EstimatedOvulation,
    val fertileWindowLabel: InsightCopy = InsightCopy.PossibleFertileWindow,
    val safetyNotice: InsightCopy = InsightCopy.SafetyNotice,
)

/** Resource names keep this presentation mapping testable without an Android runtime. */
enum class InsightCopy(val resourceName: String) {
    EstimatedNextPeriod("insight_estimated_next_period"),
    EstimatedOvulation("insight_estimated_ovulation"),
    PossibleFertileWindow("insight_possible_fertile_window"),
    NoPeriods("insight_no_periods"),
    AnotherStartNeeded("insight_another_start_needed"),
    LimitedHistory("insight_limited_history"),
    VariableCycles("insight_variable_cycles"),
    EstimatedStartPassed("insight_estimated_start_passed"),
    SafetyNotice("insight_safety_notice"),
}

fun CycleInsights.toUiState(): CycleInsightsUiState = CycleInsightsUiState(
    averageCycleDays = statistics.averageCycleLengthDays,
    sampleCount = statistics.sampleCount,
    estimatedNextPeriod = estimatedNextPeriodStart,
    estimatedOvulation = estimatedOvulationDate,
    possibleFertileWindow = possibleFertileWindow,
    observedVariation = observedVariation,
    emptyMessage = when {
        statistics.latestPeriodStart == null -> InsightCopy.NoPeriods
        statistics.sampleCount == 0 -> InsightCopy.AnotherStartNeeded
        else -> null
    },
    warnings = buildList {
        if (isLimitedHistory) add(InsightCopy.LimitedHistory)
        if (isHighlyVariable) add(InsightCopy.VariableCycles)
        if (isEstimatedPeriodLate) add(InsightCopy.EstimatedStartPassed)
    },
)
