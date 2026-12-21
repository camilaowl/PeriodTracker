package com.ca.periodtracker.ui.calendar

import com.ca.domain.model.Period
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CalendarPeriodEditState(
    val period: Period,
    val daysEditor: CalendarPeriodDaysEditState,
)

data class CalendarPeriodDaysEditState(
    val recordedDays: ClosedRange<LocalDate>,
    val deselectedDays: Set<LocalDate> = emptySet(),
    val addedDays: Set<LocalDate> = emptySet(),
) {
    internal val hasChanges: Boolean
        get() = deselectedDays.isNotEmpty() || addedDays.isNotEmpty()

    internal fun isSelected(date: LocalDate): Boolean =
        date in addedDays || (date in recordedDays && date !in deselectedDays)

    internal val selectedRange: ClosedRange<LocalDate>?
        get() {
            val remainingCount = ChronoUnit.DAYS.between(recordedDays.start, recordedDays.endInclusive) +
                1 - deselectedDays.size
            val selectedCount = remainingCount + addedDays.size
            if (selectedCount <= 0) return null

            var start = addedDays.minOrNull()
            var end = addedDays.maxOrNull()
            if (remainingCount > 0) {
                var firstRecorded = recordedDays.start
                var lastRecorded = recordedDays.endInclusive
                while (firstRecorded in deselectedDays) firstRecorded = firstRecorded.plusDays(1)
                while (lastRecorded in deselectedDays) lastRecorded = lastRecorded.minusDays(1)
                start = minOf(start ?: firstRecorded, firstRecorded)
                end = maxOf(end ?: lastRecorded, lastRecorded)
            }

            val first = start ?: return null
            val last = end ?: return null
            return (first..last).takeIf { ChronoUnit.DAYS.between(first, last) + 1 == selectedCount }
        }
}
