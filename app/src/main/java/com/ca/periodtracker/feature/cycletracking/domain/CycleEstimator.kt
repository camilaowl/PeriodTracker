package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class CycleEstimator {
    fun calculateStatistics(records: List<PeriodRecord>): CycleStatistics {
        val chronologicalStarts = records.map(PeriodRecord::startDate).sorted()
        val cycleLengths = chronologicalStarts.zipWithNext { previous, next ->
            ChronoUnit.DAYS.between(previous, next).toInt()
        }
        val recentCycleLengths = cycleLengths.takeLast(MaxRecentCycles)

        return CycleStatistics(
            chronologicalCycleLengths = cycleLengths,
            recentCycleLengths = recentCycleLengths,
            averageCycleLengthDays = recentCycleLengths.roundedArithmeticMean(),
            sampleCount = recentCycleLengths.size,
            latestPeriodStart = chronologicalStarts.lastOrNull(),
        )
    }

    fun estimate(
        records: List<PeriodRecord>,
        today: LocalDate = LocalDate.now(),
    ): CycleInsights {
        val statistics = calculateStatistics(records)
        val average = statistics.averageCycleLengthDays
        val latestStart = statistics.latestPeriodStart
        if (average == null || latestStart == null) {
            return CycleInsights(statistics = statistics)
        }

        val nextPeriod = latestStart.plusDays(average.toLong())
        val ovulation = nextPeriod.minusDays(OvulationLeadDays)
        val shortestCycle = statistics.recentCycleLengths.min()
        val longestCycle = statistics.recentCycleLengths.max()
        val variation = ObservedCycleVariation(
            shortestCycleDays = shortestCycle,
            longestCycleDays = longestCycle,
        )

        val earliestOvulation = latestStart
            .plusDays(shortestCycle.toLong())
            .minusDays(OvulationLeadDays)
        val latestOvulation = latestStart
            .plusDays(longestCycle.toLong())
            .minusDays(OvulationLeadDays)

        return CycleInsights(
            statistics = statistics,
            estimatedNextPeriodStart = nextPeriod,
            estimatedOvulationDate = ovulation,
            possibleFertileWindow = DateWindow(
                start = earliestOvulation.minusDays(SpermViabilityDays),
                endInclusive = latestOvulation.plusDays(EggViabilityDays),
            ),
            observedVariation = variation,
            isLimitedHistory = statistics.sampleCount < ReliableHistorySampleCount,
            isHighlyVariable = variation.spreadDays > HighlyVariableSpreadDays,
            isEstimatedPeriodLate = nextPeriod.isBefore(today),
        )
    }

    private fun List<Int>.roundedArithmeticMean(): Int? {
        if (isEmpty()) return null
        val sum = sumOf(Int::toLong)
        return ((sum + size / 2) / size).toInt()
    }

    private companion object {
        const val MaxRecentCycles = 6
        const val OvulationLeadDays = 14L
        const val SpermViabilityDays = 5L
        const val EggViabilityDays = 1L
        const val ReliableHistorySampleCount = 3
        const val HighlyVariableSpreadDays = 7
    }
}

data class CycleStatistics(
    val chronologicalCycleLengths: List<Int>,
    val recentCycleLengths: List<Int>,
    val averageCycleLengthDays: Int?,
    val sampleCount: Int,
    val latestPeriodStart: LocalDate?,
)

data class CycleInsights(
    val statistics: CycleStatistics,
    val estimatedNextPeriodStart: LocalDate? = null,
    val estimatedOvulationDate: LocalDate? = null,
    val possibleFertileWindow: DateWindow? = null,
    val observedVariation: ObservedCycleVariation? = null,
    val isLimitedHistory: Boolean = false,
    val isHighlyVariable: Boolean = false,
    val isEstimatedPeriodLate: Boolean = false,
)

data class DateWindow(
    val start: LocalDate,
    val endInclusive: LocalDate,
)

data class ObservedCycleVariation(
    val shortestCycleDays: Int,
    val longestCycleDays: Int,
) {
    val spreadDays: Int
        get() = longestCycleDays - shortestCycleDays
}
