package com.ca.domain.utils

import com.ca.domain.model.CurrentCycle
import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.model.Cycle
import com.ca.domain.model.CyclePrediction
import com.ca.domain.model.CyclePhase
import com.ca.domain.model.CycleStatistics
import com.ca.domain.model.DateRange
import com.ca.domain.model.Period
import com.ca.domain.model.CycleStatus
import com.ca.domain.model.settings.CyclePredictionSettings
import com.ca.domain.model.settings.UserPreferencies
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

class CycleCalculator {

    data class CycleSnapshot(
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
        val prediction = latestPeriod?.let { predict(it, statistics, settings.cyclePredictionSettings) }

        return CycleSnapshot(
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
        val predictionSettings = settings.cyclePredictionSettings
        if (predictionSettings.averageMenstruationDuration <= 0) return null

        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriodStart,
            cycleLengthDays = predictionSettings.averageCycleDuration,
            periodLengthDays = predictionSettings.averageMenstruationDuration,
        )
        val ovulationDate = estimateOvulation(expectedPeriod.startDate, predictionSettings.averageLutealPhase)
        return CyclePrediction(
            expectedPeriod = expectedPeriod,
            estimatedOvulationDate = ovulationDate,
            estimatedFertileWindow = estimateFertileWindow(ovulationDate),
            cycleLengthUsed = predictionSettings.averageCycleDuration,
            periodLengthUsed = predictionSettings.averageMenstruationDuration,
        )
    }

    private fun predict(
        lastPeriod: Period,
        statistics: CycleStatistics,
        settings: CyclePredictionSettings,
    ): CyclePrediction {
        val cycleLengthDays =
            statistics.averageCycleLengthDays
                ?: settings.averageCycleDuration.takeIf { it > 0 }
                ?: CycleConstants.CYCLE_LENGTH_DAYS

        val periodLengthDays =
            statistics.averagePeriodLengthDays
                ?: settings.averageMenstruationDuration.takeIf { it > 0 }
                ?: CycleConstants.PERIOD_LENGTH_DAYS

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
        settings: CyclePredictionSettings,
    ): CyclePrediction {
        val expectedPeriod = predictNextPeriod(
            lastPeriodStart = lastPeriodStart,
            cycleLengthDays = cycleLengthDays,
            periodLengthDays = periodLengthDays,
        )

        val ovulationDate = estimateOvulation(
            expectedPeriodStart = expectedPeriod.startDate,
            lutealPhaseDays = settings.averageLutealPhase.takeIf { it > 0 }
                ?: CycleConstants.LUTEAL_LENGTH_DAYS,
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
        from: LocalDate,
        to: LocalDate,
        asOf: LocalDate = LocalDate.now(),
    ): List<CalendarDayInfo> {
        if (from.isAfter(to)) return emptyList()

        val historyStart = asOf.minusMonths(3)
        val recentRecords = records
            .filter { it.startDate in historyStart..asOf }
            .sortedBy(Period::startDate)
        val predictionSettings = settings.cyclePredictionSettings
        val averageCycleLength = if (predictionSettings.useSmartPredictionForCycleDuration) {
            averageDays(buildCompletedCycles(recentRecords).map(Cycle::lengthDays))
        } else {
            null
        }
        val averagePeriodLength = if (predictionSettings.useSmartPredictionForPeriodDuration) {
            averageDays(recentRecords.mapNotNull { period ->
                period.durationDays?.takeIf { it > 0 && period.endDate?.isAfter(asOf) == false }
            })
        } else {
            null
        }
        val cycleLengthDays = averageCycleLength
            ?: predictionSettings.averageCycleDuration.takeIf { it > 0 }
            ?: CycleConstants.CYCLE_LENGTH_DAYS
        val periodLengthDays = (averagePeriodLength
            ?: predictionSettings.averageMenstruationDuration.takeIf { it > 0 }
            ?: CycleConstants.PERIOD_LENGTH_DAYS).coerceAtMost(cycleLengthDays)

        val lastPeriod = recentRecords.lastOrNull()
        val estimatedPeriodEnd = lastPeriod
            ?.takeIf(Period::isOngoing)
            ?.startDate
            ?.plusDays(periodLengthDays - 1L)
            ?.takeIf { it.isAfter(asOf) }
        val occupiedThrough = estimatedPeriodEnd ?: lastPeriod?.endDate ?: asOf
        val predictions = lastPeriod?.let {
            calendarPredictions(
                lastPeriodStart = it.startDate,
                lastPeriodEnd = occupiedThrough,
                cycleLengthDays = cycleLengthDays,
                periodLengthDays = periodLengthDays,
                settings = predictionSettings,
                from = from,
                to = to,
            )
        }.orEmpty()
        val forecastOverdue = lastPeriod != null &&
            ChronoUnit.DAYS.between(lastPeriod.startDate, asOf) > cycleLengthDays

        return generateSequence(from) { date ->
            if (date.isBefore(to)) date.plusDays(1) else null
        }.map { date ->
            val forecastCycleStart = predictions.lastOrNull {
                !it.expectedPeriod.startDate.isAfter(date)
            }?.expectedPeriod?.startDate
            dayInfo(
                records = records,
                predictions = predictions,
                date = date,
                today = asOf,
                ongoingEstimate = estimatedPeriodEnd != null && date.isAfter(asOf) &&
                    !date.isAfter(estimatedPeriodEnd),
                forecastCycleStart = forecastCycleStart,
                forecastOverdue = forecastOverdue,
            )
        }.toList()
    }

    private fun calendarPredictions(
        lastPeriodStart: LocalDate,
        lastPeriodEnd: LocalDate,
        cycleLengthDays: Int,
        periodLengthDays: Int,
        settings: CyclePredictionSettings,
        from: LocalDate,
        to: LocalDate,
    ): List<CyclePrediction> {
        val cyclesAtRangeStart = ChronoUnit.DAYS.between(lastPeriodStart, from) / cycleLengthDays
        val cyclesThroughPeriodEnd = ChronoUnit.DAYS.between(lastPeriodStart, lastPeriodEnd) / cycleLengthDays
        val firstCycle = maxOf(cyclesAtRangeStart, cyclesThroughPeriodEnd + 1)
        val previousStart = lastPeriodStart.plusDays((firstCycle - 1) * cycleLengthDays)
        val previousEnd = if (previousStart.isAfter(lastPeriodEnd)) {
            previousStart.plusDays(periodLengthDays - 1L)
        } else {
            lastPeriodEnd
        }

        return generateSequence(
            predict(previousStart, previousEnd, cycleLengthDays, periodLengthDays, settings),
        ) { previous ->
            predict(
                lastPeriodStart = previous.expectedPeriod.startDate,
                lastPeriodEnd = previous.expectedPeriod.endDate,
                cycleLengthDays = cycleLengthDays,
                periodLengthDays = periodLengthDays,
                settings = settings,
            )
        }.takeWhile { prediction ->
            val firstMarker = prediction.estimatedFertileWindow?.startDate
                ?: prediction.estimatedOvulationDate
                ?: prediction.expectedPeriod.startDate
            !firstMarker.isAfter(to)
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
        ongoingEstimate: Boolean = false,
        forecastCycleStart: LocalDate? = null,
        forecastOverdue: Boolean = predictions.firstOrNull()?.expectedPeriod?.startDate?.isBefore(today) == true,
    ): CalendarDayInfo {
        val actual = records.firstOrNull { period ->
            !date.isBefore(period.startDate) && !date.isAfter(period.endDate ?: today)
        }
        val estimated = actual == null && ongoingEstimate
        val canForecast = actual == null && !estimated
        val predictedPeriod = canForecast && predictions.any { date in it.expectedPeriod }
        val ovulation = canForecast && predictions.any { date == it.estimatedOvulationDate }
        val fertile = canForecast && predictions.any { it.estimatedFertileWindow?.contains(date) == true }
        val hasInfo = actual != null || estimated || predictedPeriod || ovulation || fertile
        val cycleStart = if (hasInfo) {
            forecastCycleStart.takeIf { canForecast }
                ?: records.filter { !it.startDate.isAfter(date) }.maxByOrNull(Period::startDate)?.startDate
        } else {
            null
        }
        return CalendarDayInfo(
            date = date,
            cycleDay = cycleStart?.let { cycleDay(it, date).toLong() },
            actualPeriod = actual,
            status = when {
                actual != null || estimated -> CycleStatus.Menstruation
                ovulation -> CycleStatus.EstimatedOvulation
                fertile -> CycleStatus.EstimatedFertileWindow
                predictedPeriod -> CycleStatus.OutsideEstimatedWindow
                else -> null
            },
            predictedPeriod = predictedPeriod || estimated,
            estimatedFertile = fertile,
            estimatedOvulation = ovulation,
            predictedStart = canForecast && predictions.any { date == it.expectedPeriod.startDate },
            uncertain = estimated || (canForecast && hasInfo && forecastOverdue),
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
    ): Int? = averageDays(cycles.takeLast(6).map(Cycle::lengthDays))

    private fun calculateAveragePeriodLength(
        periods: List<Period>,
    ): Int? = averageDays(periods.mapNotNull { it.durationDays?.takeIf { days -> days > 0 } }.takeLast(6))

    private fun averageDays(samples: List<Int>): Int? =
        samples.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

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
