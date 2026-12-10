package com.ca.periodtracker.ui.designsystem.utils

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.ca.domain.model.CycleStatus
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.PeriodValidationError

@Composable
fun countText(@PluralsRes resource: Int, count: Long): String = pluralStringResource(resource, count.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(), count)

fun PeriodValidationError.resourceId(): Int = when (this) {
    PeriodValidationError.StartDateInFuture -> R.string.start_future_error
    PeriodValidationError.EndDateInFuture -> R.string.end_future_error
    PeriodValidationError.EndBeforeStart -> R.string.end_before_start_error
    PeriodValidationError.OverlapsExistingPeriod -> R.string.overlap_error
    PeriodValidationError.OngoingPeriodAlreadyExists -> R.string.existing_ongoing_error
}

fun CycleStatus.resourceId(): Int = when (this) {
    CycleStatus.Menstruation -> R.string.status_menstruation
    CycleStatus.EstimatedOvulation -> R.string.status_ovulation
    CycleStatus.EstimatedFertileWindow -> R.string.status_fertile
    CycleStatus.OutsideEstimatedWindow -> R.string.status_outside
}
