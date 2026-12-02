package com.ca.periodtracker.feature.cycletracking.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class CycleEstimatorDateBoundaryTest(
    private val previousStart: String,
    private val latestStart: String,
    private val expectedNextPeriod: String,
    private val expectedOvulation: String,
) {
    @Test
    fun `estimates cross calendar boundaries with date-only arithmetic`() {
        val insights = CycleEstimator().estimate(
            records = listOf(
                PeriodRecord(startDate = LocalDate.parse(previousStart)),
                PeriodRecord(startDate = LocalDate.parse(latestStart)),
            ),
            today = LocalDate.parse(latestStart),
        )

        assertEquals(LocalDate.parse(expectedNextPeriod), insights.estimatedNextPeriodStart)
        assertEquals(LocalDate.parse(expectedOvulation), insights.estimatedOvulationDate)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{1} -> {2}")
        fun cases() = listOf(
            arrayOf("2025-11-10", "2025-12-08", "2026-01-05", "2025-12-22"),
            arrayOf("2024-01-04", "2024-02-01", "2024-02-29", "2024-02-15"),
            arrayOf("2024-11-17", "2024-12-15", "2025-01-12", "2024-12-29"),
        )
    }
}
