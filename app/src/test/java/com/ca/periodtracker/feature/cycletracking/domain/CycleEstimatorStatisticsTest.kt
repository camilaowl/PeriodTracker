package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CycleEstimatorStatisticsTest {
    private val estimator = CycleEstimator()

    @Test
    fun `unsorted starts produce chronological cycle lengths`() {
        val records = listOf(
            period("2026-02-26"),
            period("2026-01-01"),
            period("2026-01-29"),
        )

        val result = estimator.calculateStatistics(records)

        assertEquals(listOf(28, 28), result.chronologicalCycleLengths)
        assertEquals(LocalDate.parse("2026-02-26"), result.latestPeriodStart)
    }

    @Test
    fun `zero completed intervals has no average`() {
        val empty = estimator.calculateStatistics(emptyList())
        val oneStart = estimator.calculateStatistics(listOf(period("2026-01-01")))

        assertNull(empty.averageCycleLengthDays)
        assertEquals(0, empty.sampleCount)
        assertNull(oneStart.averageCycleLengthDays)
        assertEquals(0, oneStart.sampleCount)
    }

    @Test
    fun `one through six samples all contribute to the average and sample count`() {
        for (sampleCount in 1..6) {
            val lengths = (0 until sampleCount).map { 26 + it }
            val result = estimator.calculateStatistics(periodsFrom(lengths))

            assertEquals(lengths, result.recentCycleLengths)
            assertEquals(sampleCount, result.sampleCount)
            assertEquals(roundedMean(lengths), result.averageCycleLengthDays)
        }
    }

    @Test
    fun `mean uses half-up rounding`() {
        val result = estimator.calculateStatistics(periodsFrom(listOf(28, 29)))

        assertEquals(29, result.averageCycleLengthDays)
    }

    @Test
    fun `more than six samples uses only the six most recent`() {
        val result = estimator.calculateStatistics(
            periodsFrom(listOf(20, 21, 26, 27, 28, 29, 30, 31)),
        )

        assertEquals(listOf(26, 27, 28, 29, 30, 31), result.recentCycleLengths)
        assertEquals(6, result.sampleCount)
        assertEquals(29, result.averageCycleLengthDays)
        assertEquals(
            listOf(20, 21, 26, 27, 28, 29, 30, 31),
            result.chronologicalCycleLengths,
        )
    }

    @Test
    fun `statistics recalculate after add edit and delete history changes`() {
        val original = periodsFrom(listOf(28, 30))
        assertEquals(listOf(28, 30), estimator.calculateStatistics(original).recentCycleLengths)

        val added = original + period("2026-03-31")
        assertEquals(listOf(28, 30, 31), estimator.calculateStatistics(added).recentCycleLengths)

        val edited = added.map { record ->
            if (record.startDate == LocalDate.parse("2026-01-29")) {
                record.copy(startDate = LocalDate.parse("2026-01-30"))
            } else {
                record
            }
        }
        assertEquals(listOf(29, 29, 31), estimator.calculateStatistics(edited).recentCycleLengths)

        val deleted = edited.filterNot { it.startDate == LocalDate.parse("2026-02-28") }
        assertEquals(listOf(29, 60), estimator.calculateStatistics(deleted).recentCycleLengths)
    }

    private fun periodsFrom(lengths: List<Int>): List<PeriodRecord> {
        val starts = buildList {
            var date = LocalDate.of(2026, 1, 1)
            add(date)
            lengths.forEach { length ->
                date = date.plusDays(length.toLong())
                add(date)
            }
        }
        return starts.map { PeriodRecord(startDate = it) }
    }

    private fun period(date: String) = PeriodRecord(startDate = LocalDate.parse(date))

    private fun roundedMean(values: List<Int>): Int =
        ((values.sumOf(Int::toLong) + values.size / 2) / values.size).toInt()
}
