package com.ca.domain.utils

import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Cycle
import com.ca.domain.model.CycleDefaults
import com.ca.domain.model.CyclePrediction
import com.ca.domain.model.CyclePhase
import com.ca.domain.model.CycleStatistics
import com.ca.domain.model.DateRange
import com.ca.domain.model.Period
import com.ca.domain.model.UserPreferencies
import com.ca.domain.model.CycleStatus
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

    fun currentCycle(
        period: Period,
        prediction: CyclePrediction?,
        asOf: LocalDate,
    ): CurrentCycle {
        return CurrentCycle(
            period = period,
            dayNumber = cycleDay(
                cycleStart = period.startDate,
                date = asOf,
            ),
            phase = estimateCyclePhase(
                period = period,
                prediction = prediction,
                date = asOf,
            ),
        )
    }

    private fun estimateCyclePhase(
        period: Period,
        prediction: CyclePrediction?,
        date: LocalDate,
    ): CyclePhase {
        if (isMenstrualDay(period, date)) {
            return CyclePhase.MENSTRUAL
        }

        if (prediction == null) {
            return CyclePhase.UNKNOWN
        }

        if (!date.isBefore(prediction.expectedPeriod.startDate)) {
            return CyclePhase.UNKNOWN
        }

        val ovulationDate = prediction.estimatedOvulationDate
            ?: return CyclePhase.UNKNOWN

        return when {
            date.isBefore(ovulationDate) -> CyclePhase.FOLLICULAR
            date == ovulationDate -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
    }

    private fun isMenstrualDay(
        period: Period,
        date: LocalDate,
    ): Boolean {
        return !date.isBefore(period.startDate) &&
                (period.endDate == null ||
                        !date.isAfter(period.endDate))
    }

    private fun predict(
        lastPeriod: Period,
        statistics: CycleStatistics,
        defaults: CycleDefaults,
    ): CyclePrediction {
        val cycleLengthDays =
            statistics.averageCycleLengthDays
                ?: defaults.cycleLengthDays

        val periodLengthDays =
            statistics.averagePeriodLengthDays
                ?: defaults.periodLengthDays

        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriod.startDate,
            cycleLengthDays = cycleLengthDays,
            periodLengthDays = periodLengthDays,
        )

        val ovulationDate = estimateOvulation(
            expectedPeriodStart = expectedPeriod.startDate,
            lutealPhaseDays = CycleConstants.lutealLengthDays
        ).takeIf {
            it.isAfter(lastPeriod.startDate) &&
                    (lastPeriod.endDate == null ||
                            it.isAfter(lastPeriod.endDate))
        }

        val fertileWindow = ovulationDate
            ?.let { estimateFertileWindow(it) }
            ?.takeIf {
                !it.startDate.isBefore(lastPeriod.startDate)
            }

        return CyclePrediction(
            expectedPeriod = expectedPeriod,
            estimatedOvulationDate = ovulationDate,
            estimatedFertileWindow = fertileWindow,
            cycleLengthUsed = cycleLengthDays,
            periodLengthUsed = periodLengthDays,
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

    private fun statistics(
        periods: List<Period>,
        cycles: List<Cycle>,
    ): CycleStatistics {
        return CycleStatistics(
            averageCycleLengthDays = calculateAverageCycleLength(cycles),
            averagePeriodLengthDays = calculateAveragePeriodLength(periods),
            cycleSampleCount = cycles.size,
            periodSampleCount = periods.size,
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
