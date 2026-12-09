package com.ca.domain.usecase

import com.ca.domain.model.CalendarDayInfo
import com.ca.domain.repository.CalendarRepository
import com.ca.domain.repository.SettingsRepository
import com.ca.domain.model.Period
import com.ca.domain.utils.CycleCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class GetTwoWeeksDayInfo(
    private val calendarRepository: CalendarRepository,
    private val settingsRepository: SettingsRepository,
    private val calculator: CycleCalculator = CycleCalculator(),
) {
    operator fun invoke(today: Flow<LocalDate>): Flow<List<CalendarDayInfo>> =
        combine(today, calendarRepository.observePeriods(), settingsRepository.userPreferencies()) { currentDate, periods, settings ->
            val firstDay = currentDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val prediction = periods.maxByOrNull(Period::startDate)?.let { period ->
                calculator.predict(period.startDate, settings)
            }
            List(14) { offset ->
                calculator.dayInfo(
                    records = periods,
                    prediction = prediction,
                    date = firstDay.plusDays(offset.toLong()),
                    today = currentDate,
                )
            }
        }
}
