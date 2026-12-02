package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleEstimatorInsightsTest {
    private val estimator = CycleEstimator()

    @Test
    fun `28-day history produces transparent next period ovulation and fertile estimates`() {
        val insights = estimator.estimate(
            records = periods(latestStart = "2026-01-29", recentLengths = listOf(28)),
            today = LocalDate.parse("2026-02-01"),
        )

        assertEquals(LocalDate.parse("2026-02-26"), insights.estimatedNextPeriodStart)
        assertEquals(LocalDate.parse("2026-02-12"), insights.estimatedOvulationDate)
        assertEquals(
            DateWindow(
                start = LocalDate.parse("2026-02-07"),
                endInclusive = LocalDate.parse("2026-02-13"),
            ),
            insights.possibleFertileWindow,
        )
    }

    @Test
    fun `fertile window expands using shortest and longest recent cycles`() {
        val latestStart = LocalDate.parse("2026-03-01")
        val insights = estimator.estimate(
            records = periods(latestStart.toString(), listOf(26, 32)),
            today = latestStart,
        )

        assertEquals(
            DateWindow(
                start = latestStart.plusDays(26 - 14 - 5L),
                endInclusive = latestStart.plusDays(32 - 14 + 1L),
            ),
            insights.possibleFertileWindow,
        )
        assertEquals(ObservedCycleVariation(26, 32), insights.observedVariation)
        assertEquals(6, insights.observedVariation?.spreadDays)
    }

    @Test
    fun `insufficient history returns no calendar estimates or warnings`() {
        val insights = estimator.estimate(
            records = listOf(PeriodRecord(startDate = LocalDate.parse("2026-01-01"))),
            today = LocalDate.parse("2026-01-02"),
        )

        assertNull(insights.estimatedNextPeriodStart)
        assertNull(insights.estimatedOvulationDate)
        assertNull(insights.possibleFertileWindow)
        assertNull(insights.observedVariation)
        assertFalse(insights.isLimitedHistory)
        assertFalse(insights.isHighlyVariable)
        assertFalse(insights.isEstimatedPeriodLate)
    }

    @Test
    fun `fewer than three cycles is limited history`() {
        assertTrue(estimate(listOf(28)).isLimitedHistory)
        assertTrue(estimate(listOf(28, 29)).isLimitedHistory)
        assertFalse(estimate(listOf(28, 29, 30)).isLimitedHistory)
    }

    @Test
    fun `spread above seven days is highly variable`() {
        assertFalse(estimate(listOf(25, 32)).isHighlyVariable)
        assertTrue(estimate(listOf(25, 33)).isHighlyVariable)
    }

    @Test
    fun `passed estimate is marked late and never auto-advanced`() {
        val insights = estimator.estimate(
            records = periods(latestStart = "2026-01-01", recentLengths = listOf(28, 28, 28)),
            today = LocalDate.parse("2026-03-15"),
        )

        assertEquals(LocalDate.parse("2026-01-29"), insights.estimatedNextPeriodStart)
        assertTrue(insights.isEstimatedPeriodLate)
    }

    @Test
    fun `estimate today is not late`() {
        val insights = estimator.estimate(
            records = periods(latestStart = "2026-01-01", recentLengths = listOf(28)),
            today = LocalDate.parse("2026-01-29"),
        )

        assertFalse(insights.isEstimatedPeriodLate)
    }

    private fun estimate(lengths: List<Int>): CycleInsights = estimator.estimate(
        records = periods(latestStart = "2026-06-01", recentLengths = lengths),
        today = LocalDate.parse("2026-06-02"),
    )

    private fun periods(
        latestStart: String,
        recentLengths: List<Int>,
    ): List<PeriodRecord> {
        var date = LocalDate.parse(latestStart)
        val startsNewestFirst = buildList {
            add(date)
            recentLengths.asReversed().forEach { length ->
                date = date.minusDays(length.toLong())
                add(date)
            }
        }
        return startsNewestFirst.map { PeriodRecord(startDate = it) }
    }
}
