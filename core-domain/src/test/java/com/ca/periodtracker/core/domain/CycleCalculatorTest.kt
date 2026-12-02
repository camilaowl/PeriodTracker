package com.ca.periodtracker.core.domain

import com.ca.domain.model.UserPreferencies
import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class CycleCalculatorTest {
    private val calculator = CycleCalculator()
    private val january = LocalDate.parse("2026-01-01")
    private fun period(start: LocalDate = january, days: Int? = 5) =
        PeriodRecord(start.toEpochDay(), start, days?.let { start.plusDays(it.toLong() - 1) })

    @Test fun `cycle boundaries and inclusive durations come only from actual dates`() {
        val first = period()
        val second = period(january.plusDays(28), null)
        val statistics = calculator.statistics(listOf(second, first))
        assertEquals(CompletedCycle(first, january.plusDays(27), 28), statistics.completedCycles.single())
        assertEquals(second, statistics.currentPeriod)
        assertEquals(1L, calculator.cycleDay(listOf(first), january))
        assertEquals(28L, calculator.cycleDay(listOf(first, second), january.plusDays(27)))
        assertEquals(1L, calculator.cycleDay(listOf(first, second), second.startDate))
        assertNull(calculator.cycleDay(listOf(first), january.minusDays(1)))
        assertEquals(1L, calculator.duration(period(days = 1)))
        assertNull(calculator.duration(second))
        assertEquals(3L, calculator.duration(second, second.startDate.plusDays(2)))
    }

    @Test fun `configured predictions start with one actual start and exact ovulation offset`() {
        assertNull(calculator.predict(emptyList(), UserPreferencies(), january))
        val predicted = calculator.predict(listOf(period()), UserPreferencies(), january)!!
        assertEquals(DateRange(LocalDate.parse("2026-01-29"), LocalDate.parse("2026-02-02")), predicted.nextPeriod)
        assertEquals(LocalDate.parse("2026-01-14"), predicted.ovulationDate)
        assertEquals(DateRange(LocalDate.parse("2026-01-09"), LocalDate.parse("2026-01-15")), predicted.fertileWindow)
        assertEquals(28L, predicted.daysUntilNextPeriod)
        val changed = calculator.predict(listOf(period()), UserPreferencies(4, 30, 12), january)!!
        assertEquals(january.plusDays(30), changed.nextPeriod.start)
        assertEquals(january.plusDays(17), changed.ovulationDate)
    }

    @Test fun `short settings retain exact window and large integer settings do not wrap`() {
        val short = calculator.predict(listOf(period()), UserPreferencies(1, 2, 1), january)!!
        assertEquals(january, short.ovulationDate)
        assertEquals(january.minusDays(5), short.fertileWindow.start)
        val long = calculator.predict(listOf(period()), UserPreferencies(Int.MAX_VALUE - 1, Int.MAX_VALUE, 1), january)!!
        assertEquals(january.plusDays(Int.MAX_VALUE.toLong()), long.nextPeriod.start)
        assertEquals(long.nextPeriod.start.plusDays(Int.MAX_VALUE.toLong() - 2), long.nextPeriod.endInclusive)
    }

    @Test fun `predictions use the stored durations independently`() {
        val settings = UserPreferencies(0, 0, 14)
        val records = listOf(period())
        val prediction = calculator.predict(records, settings, january)!!
        assertEquals(DateRange(january, january.minusDays(1)), prediction.nextPeriod)
        assertEquals(january.minusDays(15), prediction.ovulationDate)
        assertEquals(0f, calculator.progress(emptyList(), settings, january))
        assertEquals(1f, calculator.progress(records, settings, january))
    }

    @Test fun `statistics independently select six completed cycles and periods`() {
        val lengths = listOf(40L, 26, 27, 28, 29, 30, 31)
        val starts = lengths.runningFold(january) { start, length -> start.plusDays(length) }
        val durations = listOf(9, 3, 4, 5, 6, 7, 8)
        val records = starts.mapIndexed { index, start -> period(start, durations.getOrNull(index)) }
        val result = calculator.statistics(records.reversed())
        assertEquals(7, result.completedCycles.size)
        assertEquals(lengths.takeLast(6), result.recentCycles.map { it.lengthDays })
        assertEquals(29L, result.averageCycleDays)
        assertEquals(28.5, result.exactCycleMean!!, 0.0)
        assertEquals(6L, result.averagePeriodDays)
        assertEquals(6, result.periodSampleCount)
        assertNull(calculator.statistics(emptyList()).averageCycleDays)
        assertEquals(5L, calculator.statistics(listOf(period())).averagePeriodDays)
        assertNull(calculator.statistics(listOf(period())).averageCycleDays)
    }

    @Test fun `overdue predictions never reset or extrapolate records`() {
        val records = listOf(period())
        val today = LocalDate.parse("2026-02-01")
        val prediction = calculator.predict(records, UserPreferencies(), today)!!
        assertEquals(-3L, prediction.daysUntilNextPeriod)
        assertTrue(prediction.isUncertain)
        assertEquals(32L, calculator.cycleDay(records, today))
        assertEquals(1f, calculator.progress(records, UserPreferencies(), today))
        val later = calculator.dayInfo(records, prediction, LocalDate.parse("2026-03-01"), today)
        assertFalse(later.predictedPeriod)
        assertFalse(later.estimatedFertile)
        assertEquals(0L, calculator.predict(records, UserPreferencies(), prediction.nextPeriod.start)!!.daysUntilNextPeriod)
    }

    @Test fun `actual and ongoing records take priority over all estimated states`() {
        val shortSettings = UserPreferencies(1, 2, 1)
        val record = period(days = null)
        val prediction = calculator.predict(listOf(record), shortSettings, january.plusDays(1))
        val today = calculator.dayInfo(listOf(record), prediction, january, january.plusDays(1))
        assertEquals(CycleStatus.Menstruation, today.status)
        assertFalse(today.estimatedOvulation)
        assertFalse(today.estimatedFertile)
        assertNull(calculator.dayInfo(listOf(record), prediction, january.plusDays(2), january.plusDays(1)).actualPeriod)
        val usual = calculator.predict(listOf(period()), UserPreferencies(), january)!!
        assertEquals(CycleStatus.EstimatedOvulation, calculator.dayInfo(listOf(period()), usual, usual.ovulationDate, january).status)
        assertEquals(CycleStatus.EstimatedFertileWindow, calculator.dayInfo(listOf(period()), usual, usual.fertileWindow.start, january).status)
        assertEquals(CycleStatus.OutsideEstimatedWindow, calculator.dayInfo(listOf(period()), usual, january.plusDays(20), january).status)
    }

    @Test fun `corrections deletions sparse history and calendar boundaries remain literal`() {
        val march = period(LocalDate.parse("2026-03-01"))
        assertEquals(59L, calculator.statistics(listOf(period(), march)).averageCycleDays)
        val feb = period(LocalDate.parse("2026-02-01"))
        assertEquals(listOf(31L, 28L), calculator.statistics(listOf(period(), feb, march)).completedCycles.map { it.lengthDays })
        assertNull(calculator.predict(emptyList(), UserPreferencies(), january))
        assertEquals(LocalDate.parse("2027-01-12"), calculator.predict(listOf(period(LocalDate.parse("2026-12-15"))), UserPreferencies(), january)!!.nextPeriod.start)
        assertEquals(29L, calculator.statistics(listOf(period(LocalDate.parse("2028-02-01")), period(LocalDate.parse("2028-03-01")))).averageCycleDays)
        val originalZone = TimeZone.getDefault()
        try {
            val records = listOf(period(LocalDate.parse("2026-03-07")), period(LocalDate.parse("2026-04-04")))
            for (zone in listOf("America/New_York", "Europe/Kyiv", "Pacific/Auckland")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone))
                assertEquals(28L, calculator.statistics(records).averageCycleDays)
                assertEquals(5L, calculator.duration(records.first()))
            }
        } finally { TimeZone.setDefault(originalZone) }
    }

    @Test fun `local date source refreshes all date-dependent consumers`() {
        var date = january
        val source = CurrentDateSource { date }
        date = date.plusDays(1)
        source.refresh()
        assertEquals(date, source.today.value)
    }
}
