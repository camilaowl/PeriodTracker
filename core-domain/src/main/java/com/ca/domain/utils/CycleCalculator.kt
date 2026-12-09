package com.ca.domain.utils

import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Cycle
import com.ca.domain.model.CycleDefaults
import com.ca.domain.model.CyclePrediction
import com.ca.domain.model.CycleStatistics
import com.ca.domain.model.DateRange
import com.ca.domain.model.Period
import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.core.domain.CycleStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

class CycleCalculator(
//    private val currentDate: LocalDate,
//    private val periodRecords: List<Period>,
//    private val cycleDefaults: CycleDefaults
) {

    data class CycleSnapshot(
        val asOf: LocalDate,
        val currentCycle: CurrentCycle?,
        val statistics: CycleStatistics,
        val prediction: CyclePrediction?,
        val completedCycles: List<Cycle>,
    )

//    fun calculate(
//        periodRecords: List<Period>,
//        cycleDefaults: CycleDefaults,
//        currentDate: LocalDate
//    ): CycleSnapshot {
//        val history = validateAndSort(periods, asOf)
//
//        val completedCycles = buildCompletedCycles(history)
//
//        val statistics = calculateStatistics(
//            periods = history,
//            cycles = completedCycles,
//        )
//
//        val latestPeriod = history.lastOrNull()
//
//        val prediction = latestPeriod?.let {
//            predict(it, statistics, defaults)
//        }
//
//        val currentCycle = latestPeriod?.let {
//            calculateCurrentCycle(it, prediction, asOf)
//        }
//
//        return CycleSnapshot(
//            asOf = asOf,
//            currentCycle = currentCycle,
//            statistics = statistics,
//            prediction = prediction,
//            completedCycles = completedCycles,
//        )
//    }

    fun cycleDay(
        cycleStart: LocalDate,
        date: LocalDate,
    ): Int {
        return ChronoUnit.DAYS
            .between(cycleStart, date)
            .toInt() + 1
    }

    fun predict(lastPeriodStart: LocalDate, settings: UserPreferencies): CyclePrediction? {
        if (settings.averageMenstruationDuration <= 0) return null

        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriodStart,
            cycleLengthDays = settings.averageCycleDuration,
            periodLengthDays = settings.averageMenstruationDuration,
        )
        val ovulation = estimateOvulation(expectedPeriod.startDate, settings.averageLutealPhase)
        return CyclePrediction(
            expectedPeriod = expectedPeriod,
            estimatedOvulationDate = ovulation,
            estimatedFertileWindow = estimateFertileWindow(ovulation),
            cycleLengthUsed = settings.averageCycleDuration,
            periodLengthUsed = settings.averageMenstruationDuration,
        )
    }

    fun dayInfo(
        records: List<Period>,
        prediction: CyclePrediction?,
        date: LocalDate,
        today: LocalDate,
    ): CalendarDayInfo {
        val actual = records.firstOrNull { period ->
            !date.isBefore(period.startDate) && !date.isAfter(period.endDate ?: today)
        }
        val predictedPeriod = actual == null && prediction?.expectedPeriod?.contains(date) == true
        val ovulation = actual == null && prediction?.estimatedOvulationDate == date
        val fertile = actual == null && prediction?.estimatedFertileWindow?.contains(date) == true
        val hasInfo = actual != null || predictedPeriod || ovulation || fertile
        val cycleStart = if (hasInfo) {
            records.filter { !it.startDate.isAfter(date) }.maxByOrNull(Period::startDate)?.startDate
        } else {
            null
        }
        return CalendarDayInfo(
            date = date,
            cycleDay = cycleStart?.let { cycleDay(it, date).toLong() },
            actualPeriod = actual,
            status = when {
                actual != null -> CycleStatus.Menstruation
                ovulation -> CycleStatus.EstimatedOvulation
                fertile -> CycleStatus.EstimatedFertileWindow
                predictedPeriod -> CycleStatus.OutsideEstimatedWindow
                else -> null
            },
            predictedPeriod = predictedPeriod,
            estimatedFertile = fertile,
            estimatedOvulation = ovulation,
            predictedStart = actual == null && prediction?.expectedPeriod?.startDate == date,
            uncertain = actual == null && hasInfo && prediction != null &&
                prediction.expectedPeriod.startDate.isBefore(today),
        )
    }

    fun calculateAverageCycleLength(
        cycles: List<Cycle>,
    ): Int? {
        return cycles
            .takeLast(6)
            .takeIf { it.isNotEmpty() }
            ?.map { it.lengthDays }
            ?.average()
            ?.roundToInt()
    }

    private fun calculateAveragePeriodLength(
        periods: List<Period>,
    ): Int? {
        return periods
            .mapNotNull { it.durationDays }
            .takeLast(6)
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.roundToInt()
    }

    private fun predictNextPeriod(
        lastPeriodStart: LocalDate,
        cycleLengthDays: Int,
        periodLengthDays: Int,
    ): DateRange {
        val start = lastPeriodStart.plusDays(
            cycleLengthDays.toLong()
        )

        val end = start.plusDays(
            periodLengthDays.toLong() - 1
        )

        return DateRange(start, end)
    }

    private fun estimateOvulation(
        expectedPeriodStart: LocalDate,
        lutealPhaseDays: Int,
    ): LocalDate {
        return expectedPeriodStart.minusDays(lutealPhaseDays.toLong() + 1)
    }

    private fun estimateFertileWindow(
        ovulationDate: LocalDate,
    ): DateRange {
        return DateRange(
            startDate = ovulationDate.minusDays(5),
            endDate = ovulationDate.plusDays(1),
        )
    }
}
