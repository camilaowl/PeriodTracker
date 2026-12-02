package com.ca.periodtracker.core.domain

import com.ca.periodtracker.core.model.PeriodRecord
import com.ca.periodtracker.core.model.UserSettings
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

data class DateRange(val start: LocalDate, val endInclusive: LocalDate) {
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)
}

data class CompletedCycle(val period: PeriodRecord, val endDate: LocalDate, val lengthDays: Long)

data class CycleStatistics(
    val completedCycles: List<CompletedCycle> = emptyList(),
    val recentCycles: List<CompletedCycle> = emptyList(),
    val averageCycleDays: Long? = null,
    val exactCycleMean: Double? = null,
    val averagePeriodDays: Long? = null,
    val periodSampleCount: Int = 0,
    val currentPeriod: PeriodRecord? = null,
)

data class CyclePrediction(
    val nextPeriod: DateRange,
    val ovulationDate: LocalDate,
    val fertileWindow: DateRange,
    val daysUntilNextPeriod: Long,
) {
    val isUncertain: Boolean get() = daysUntilNextPeriod < 0
}

enum class CycleStatus { Menstruation, EstimatedOvulation, EstimatedFertileWindow, OutsideEstimatedWindow }

data class CalendarDayInfo(
    val date: LocalDate,
    val cycleDay: Long?,
    val actualPeriod: PeriodRecord?,
    val status: CycleStatus?,
    val predictedPeriod: Boolean,
    val estimatedFertile: Boolean,
    val estimatedOvulation: Boolean,
    val predictedStart: Boolean,
    val uncertain: Boolean,
)

/** Calendar-only arithmetic; these values never become stored menstrual records. */
class CycleCalculator {
    fun cycleDay(records: List<PeriodRecord>, date: LocalDate): Long? = records
        .filter { !it.startDate.isAfter(date) }.maxByOrNull(PeriodRecord::startDate)
        ?.let { DAYS.between(it.startDate, date) + 1 }

    fun duration(period: PeriodRecord, throughDate: LocalDate? = null): Long? =
        (period.endDate ?: throughDate)?.let { DAYS.between(period.startDate, it) + 1 }

    fun statistics(records: List<PeriodRecord>): CycleStatistics {
        val sorted = records.sortedBy(PeriodRecord::startDate)
        val completed = sorted.zipWithNext { previous, next ->
            CompletedCycle(previous, next.startDate.minusDays(1), DAYS.between(previous.startDate, next.startDate))
        }
        val recent = completed.takeLast(6)
        val periods = sorted.filter { it.endDate != null }.takeLast(6)
        val lengths = recent.map(CompletedCycle::lengthDays)
        return CycleStatistics(
            completedCycles = completed,
            recentCycles = recent,
            averageCycleDays = lengths.roundedMean(),
            exactCycleMean = lengths.takeIf { it.isNotEmpty() }?.average(),
            averagePeriodDays = periods.map { requireNotNull(duration(it)) }.roundedMean(),
            periodSampleCount = periods.size,
            currentPeriod = sorted.lastOrNull(),
        )
    }

    fun predict(records: List<PeriodRecord>, settings: UserSettings, today: LocalDate): CyclePrediction? {
        require(SettingsValidator.validate(settings) == null)
        val latest = records.maxByOrNull(PeriodRecord::startDate)?.startDate ?: return null
        val next = latest.plusDays(settings.cycleLengthDays.toLong())
        val ovulation = latest.plusDays(settings.cycleLengthDays.toLong() - settings.lutealPhaseDurationDays - 1)
        return CyclePrediction(
            DateRange(next, next.plusDays(settings.periodDurationDays.toLong() - 1)),
            ovulation,
            DateRange(ovulation.minusDays(5), ovulation.plusDays(1)),
            DAYS.between(today, next),
        )
    }

    fun dayInfo(records: List<PeriodRecord>, prediction: CyclePrediction?, date: LocalDate, today: LocalDate): CalendarDayInfo {
        val actual = records.firstOrNull { date in DateRange(it.startDate, it.endDate ?: today) }
        val ovulation = actual == null && prediction?.ovulationDate == date
        val fertile = actual == null && prediction?.fertileWindow?.contains(date) == true
        return CalendarDayInfo(
            date, cycleDay(records, date), actual,
            when {
                actual != null -> CycleStatus.Menstruation
                ovulation -> CycleStatus.EstimatedOvulation
                fertile -> CycleStatus.EstimatedFertileWindow
                prediction != null -> CycleStatus.OutsideEstimatedWindow
                else -> null
            },
            predictedPeriod = actual == null && prediction?.nextPeriod?.contains(date) == true,
            estimatedFertile = fertile,
            estimatedOvulation = ovulation,
            predictedStart = actual == null && prediction?.nextPeriod?.start == date,
            uncertain = prediction?.isUncertain == true && actual == null,
        )
    }

    fun progress(records: List<PeriodRecord>, settings: UserSettings, today: LocalDate): Float =
        ((cycleDay(records, today) ?: 0).toFloat() / settings.cycleLengthDays).coerceIn(0f, 1f)

    private fun List<Long>.roundedMean(): Long? =
        if (isEmpty()) null else (sum() + size / 2) / size
}
