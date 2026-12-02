package com.ca.periodtracker.core.domain

import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodRecordValidatorTest {
    private val today = LocalDate.of(2026, 12, 1)
    private val validator = PeriodRecordValidator { today }

    @Test
    fun `completed period is valid when dates are ordered and do not overlap`() {
        val result = validator.validate(
            candidate = record(start = "2026-11-20", end = "2026-11-24"),
            existingRecords = listOf(record(id = 1, start = "2026-10-20", end = "2026-10-24")),
        )

        assertEquals(PeriodValidationResult.Valid, result)
    }

    @Test
    fun `single-day and ongoing periods are valid`() {
        assertEquals(
            PeriodValidationResult.Valid,
            validator.validate(record(start = "2026-11-20", end = "2026-11-20"), emptyList()),
        )
        assertEquals(
            PeriodValidationResult.Valid,
            validator.validate(record(start = "2026-11-20"), emptyList()),
        )
    }

    @Test
    fun `finishing an ongoing period ignores the record being edited`() {
        val ongoing = record(id = 7, start = "2026-11-20")
        val result = validator.validate(
            candidate = ongoing.copy(endDate = LocalDate.parse("2026-11-24")),
            existingRecords = listOf(ongoing),
        )

        assertEquals(PeriodValidationResult.Valid, result)
    }

    @Test
    fun `future start date is rejected`() {
        assertInvalid(
            PeriodValidationError.StartDateInFuture,
            validator.validate(record(start = "2026-12-02"), emptyList()),
        )
    }

    @Test
    fun `future end date is rejected`() {
        assertInvalid(
            PeriodValidationError.EndDateInFuture,
            validator.validate(record(start = "2026-11-29", end = "2026-12-02"), emptyList()),
        )
    }

    @Test
    fun `end before start is rejected`() {
        assertInvalid(
            PeriodValidationError.EndBeforeStart,
            validator.validate(record(start = "2026-11-20", end = "2026-11-19"), emptyList()),
        )
    }

    @Test
    fun `overlap on either boundary is rejected`() {
        val existing = record(id = 1, start = "2026-11-20", end = "2026-11-24")

        assertInvalid(
            PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(record(start = "2026-11-18", end = "2026-11-20"), listOf(existing)),
        )
        assertInvalid(
            PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(record(start = "2026-11-24", end = "2026-11-26"), listOf(existing)),
        )
    }

    @Test
    fun `period immediately before or after another period does not overlap`() {
        val existing = record(id = 1, start = "2026-11-20", end = "2026-11-24")

        assertEquals(
            PeriodValidationResult.Valid,
            validator.validate(record(start = "2026-11-18", end = "2026-11-19"), listOf(existing)),
        )
        assertEquals(
            PeriodValidationResult.Valid,
            validator.validate(record(start = "2026-11-25", end = "2026-11-26"), listOf(existing)),
        )
    }

    @Test
    fun `second ongoing period is rejected with a specific error`() {
        val existing = record(id = 1, start = "2026-11-20")

        assertInvalid(
            PeriodValidationError.OngoingPeriodAlreadyExists,
            validator.validate(record(start = "2026-11-25"), listOf(existing)),
        )
    }

    @Test
    fun `completed period cannot overlap an ongoing period`() {
        val existing = record(id = 1, start = "2026-11-20")

        assertInvalid(
            PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(record(start = "2026-11-25", end = "2026-11-27"), listOf(existing)),
        )
    }

    @Test
    fun `edit excludes only the edited record and still validates against the rest`() {
        val first = record(id = 1, start = "2026-10-20", end = "2026-10-24")
        val second = record(id = 2, start = "2026-11-20", end = "2026-11-24")

        assertEquals(
            PeriodValidationResult.Valid,
            validator.validate(first.copy(endDate = LocalDate.parse("2026-10-25")), listOf(first, second)),
        )
        assertInvalid(
            PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(first.copy(endDate = LocalDate.parse("2026-11-20")), listOf(first, second)),
        )
    }

    @Test
    fun `bleeding duration is inclusive and unavailable for ongoing periods`() {
        assertEquals(5, record(start = "2026-11-20", end = "2026-11-24").bleedingDays)
        assertNull(record(start = "2026-11-20").bleedingDays)
    }

    @Test fun `duplicate starts reject but unchanged self edit remains valid`() {
        val saved = record(1, "2026-11-01", "2026-11-03")
        assertInvalid(PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(record(start = "2026-11-01"), listOf(saved)))
        assertEquals(PeriodValidationResult.Valid, validator.validate(saved, listOf(saved)))
    }

    @Test fun `historical period cannot become ongoing while a later record exists`() {
        val older = record(1, "2026-10-01", "2026-10-05")
        val later = record(2, "2026-11-01", "2026-11-05")
        assertInvalid(PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(older.copy(endDate = null), listOf(older, later)))
        assertInvalid(PeriodValidationError.OverlapsExistingPeriod,
            validator.validate(later.copy(startDate = LocalDate.parse("2026-10-03")), listOf(older, later)))
    }

    @Test fun `completed history can be backfilled before an ongoing period`() {
        val ongoing = record(2, "2026-11-01")
        assertEquals(PeriodValidationResult.Valid, validator.validate(
            record(start = "2026-10-01", end = "2026-10-05"), listOf(ongoing)))
    }

    @Test fun `complete resulting history is validated`() {
        assertInvalid(PeriodValidationError.EndBeforeStart, validator.validate(
            record(start = "2026-11-01", end = "2026-11-05"),
            listOf(record(1, "2026-10-05", "2026-10-01"))))
    }

    private fun assertInvalid(
        expected: PeriodValidationError,
        result: PeriodValidationResult,
    ) {
        assertEquals(PeriodValidationResult.Invalid(expected), result)
    }

    private fun record(
        id: Long = 0,
        start: String,
        end: String? = null,
    ) = PeriodRecord(
        id = id,
        startDate = LocalDate.parse(start),
        endDate = end?.let(LocalDate::parse),
    )
}
