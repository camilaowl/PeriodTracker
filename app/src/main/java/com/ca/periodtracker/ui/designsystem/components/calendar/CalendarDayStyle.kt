package com.ca.periodtracker.ui.designsystem.components.calendar

import com.ca.domain.model.CalendarDayInfo
import java.time.LocalDate

enum class CalendarDayStyle {
    RecordedPeriod,
    EstimatedPeriod,
    FertileWindow,
    Ovulation,
    PredictedPeriod,
    None
}

fun CalendarDayInfo.toDayStyle(): CalendarDayStyle {
    val isRecordedPeriod = actualPeriod?.startDate?.let {
        date in it.rangeTo(actualPeriod?.endDate ?: LocalDate.now())
    }

    return when(true) {
        isRecordedPeriod -> CalendarDayStyle.RecordedPeriod
        predictedPeriod -> CalendarDayStyle.PredictedPeriod
        estimatedOvulation -> CalendarDayStyle.Ovulation
        estimatedFertile -> CalendarDayStyle.FertileWindow
        else -> CalendarDayStyle.None
    }
}