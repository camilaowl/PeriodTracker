package com.ca.domain.utils

import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Cycle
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

private const val CALENDAR_FORECAST_COUNT = 6

class CycleCalculator {

    data class CycleSnapshot(
        val asOf: LocalDate,
        val currentCycle: CurrentCycle?,
        val statistics: CycleStatistics,
        val prediction: CyclePrediction?,
        val completedCycles: List<Cycle>,
    )

    fun calculate(
        periodRecords: List<Period>,
        settings: UserPreferencies,
        asOf: LocalDate,
    ): CycleSnapshot {
        val history = periodRecords.filter { !it.startDate.isAfter(asOf) }.sortedBy(Period::startDate)
        val completedCycles = buildCompletedCycles(history)
        val statistics = statistics(history, completedCycles)
        val latestPeriod = history.lastOrNull()
        val prediction = latestPeriod?.let { predict(it, statistics, settings) }

        return CycleSnapshot(
            asOf = asOf,
            currentCycle = latestPeriod?.let { currentCycle(it, prediction, asOf) },
            statistics = statistics,
            prediction = prediction,
            completedCycles = completedCycles,
        )
    }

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

    fun predict(lastPeriodStart: LocalDate, settings: UserPreferencies): CyclePrediction? {
        if (settings.averageMenstruationDuration <= 0) return null

        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriodStart,
            cycleLengthDays = settings.averageCycleDuration,
            periodLengthDays = settings.averageMenstruationDuration,
        )
        val ovulationDate = estimateOvulation(expectedPeriod.startDate, settings.averageLutealPhase)
        return CyclePrediction(
            expectedPeriod = expectedPeriod,
            estimatedOvulationDate = ovulationDate,
            estimatedFertileWindow = estimateFertileWindow(ovulationDate),
            cycleLengthUsed = settings.averageCycleDuration,
            periodLengthUsed = settings.averageMenstruationDuration,
        )
    }

    private fun predict(
        lastPeriod: Period,
        statistics: CycleStatistics,
        settings: UserPreferencies,
    ): CyclePrediction {
        val cycleLengthDays =
            statistics.averageCycleLengthDays
                ?: settings.averageCycleDuration.takeIf { it > 0 }
                ?: CycleConstants.cycleLengthDays

        val periodLengthDays =
            statistics.averagePeriodLengthDays
                ?: settings.averageMenstruationDuration.takeIf { it > 0 }
                ?: CycleConstants.periodLengthDays

        return predict(
            lastPeriodStart = lastPeriod.startDate,
            lastPeriodEnd = lastPeriod.endDate,
            cycleLengthDays = cycleLengthDays,
            periodLengthDays = periodLengthDays,
            settings = settings,
        )
    }

    private fun predict(
        lastPeriodStart: LocalDate,
        lastPeriodEnd: LocalDate?,
        cycleLengthDays: Int,
        periodLengthDays: Int,
        settings: UserPreferencies,
    ): CyclePrediction {
        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriodStart,
            cycleLengthDays = cycleLengthDays,
            periodLengthDays = periodLengthDays,
        )

        val ovulationDate = estimateOvulation(
            expectedPeriodStart = expectedPeriod.startDate,
            lutealPhaseDays = settings.averageLutealPhase.takeIf { it > 0 }
                ?: CycleConstants.lutealLengthDays,
        ).takeIf {
            it.isAfter(lastPeriodStart) && (lastPeriodEnd == null || it.isAfter(lastPeriodEnd))
        }

        val fertileWindow = ovulationDate
            ?.let { estimateFertileWindow(it) }
            ?.takeIf {
                !it.startDate.isBefore(lastPeriodStart)
            }

        return CyclePrediction(
            expectedPeriod = expectedPeriod,
            estimatedOvulationDate = ovulationDate,
            estimatedFertileWindow = fertileWindow,
            cycleLengthUsed = cycleLengthDays,
            periodLengthUsed = periodLengthDays,
        )
    }

    fun calendarDaysForRange(
        records: List<Period>,
        settings: UserPreferencies,
        snapshot: CycleSnapshot,
        from: LocalDate,
        to: LocalDate,
    ): List<CalendarDayInfo> {
        if (from.isAfter(to)) return emptyList()

        val predictions = generateSequence(snapshot.prediction) { previous ->
            predict(
                lastPeriodStart = previous.expectedPeriod.startDate,
                lastPeriodEnd = previous.expectedPeriod.endDate,
                cycleLengthDays = previous.cycleLengthUsed,
                periodLengthDays = previous.periodLengthUsed,
                settings = settings,
            )
        }.take(CALENDAR_FORECAST_COUNT).toList()

        return generateSequence(from) { date ->
            if (date.isBefore(to)) date.plusDays(1) else null
        }.map { date ->
            dayInfo(records, predictions, date, snapshot.asOf)
        }.toList()
    }

    fun dayInfo(
        records: List<Period>,
        prediction: CyclePrediction?,
        date: LocalDate,
        today: LocalDate,
    ): CalendarDayInfo = dayInfo(records, listOfNotNull(prediction), date, today)

    private fun dayInfo(
        records: List<Period>,
        predictions: List<CyclePrediction>,
        date: LocalDate,
        today: LocalDate,
    ): CalendarDayInfo {
        val actual = records.firstOrNull { period ->
            !date.isBefore(period.startDate) && !date.isAfter(period.endDate ?: today)
        }
        val predictedPeriod = actual == null && predictions.any { date in it.expectedPeriod }
        val ovulation = actual == null && predictions.any { date == it.estimatedOvulationDate }
        val fertile = actual == null && predictions.any { it.estimatedFertileWindow?.contains(date) == true }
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
            predictedStart = actual == null && predictions.any { date == it.expectedPeriod.startDate },
            uncertain = actual == null && hasInfo &&
                predictions.firstOrNull()?.expectedPeriod?.startDate?.isBefore(today) == true,
        )
    }

    fun statistics(periods: List<Period>): CycleStatistics {
        val history = periods.sortedBy(Period::startDate)
        return statistics(history, buildCompletedCycles(history))
    }

    private fun buildCompletedCycles(history: List<Period>): List<Cycle> = history
        .asSequence()
        .zipWithNext()
        .mapNotNull { (period, nextPeriod) ->
            val endDate = period.endDate ?: return@mapNotNull null
            if (endDate.isBefore(period.startDate) || !endDate.isBefore(nextPeriod.startDate)) {
                return@mapNotNull null
            }
            Cycle(period, nextPeriod.startDate)
        }.toList()

    private fun statistics(
        periods: List<Period>,
        cycles: List<Cycle>,
    ): CycleStatistics {
        return CycleStatistics(
            averageCycleLengthDays = calculateAverageCycleLength(cycles),
            averagePeriodLengthDays = calculateAveragePeriodLength(periods),
            cycleSampleCount = cycles.size,
            periodSampleCount = periods.size,
            completedCycles = cycles,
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
            .mapNotNull { it.durationDays?.takeIf { days -> days > 0 } }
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
