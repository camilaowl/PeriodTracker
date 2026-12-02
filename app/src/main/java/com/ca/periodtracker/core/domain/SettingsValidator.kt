package com.ca.periodtracker.core.domain

import com.ca.periodtracker.core.model.UserSettings

object SettingsValidator {
    fun parseDays(input: String): Int? = input.trim().takeIf { text ->
        text.isNotEmpty() && text.all { it in '0'..'9' }
    }?.toIntOrNull()?.takeIf { it > 0 }

    fun validate(settings: UserSettings): SettingsValidationError? = when {
        settings.periodDurationDays <= 0 || settings.cycleLengthDays <= 0 ||
            settings.lutealPhaseDurationDays <= 0 -> SettingsValidationError.PositiveWholeNumber
        settings.periodDurationDays >= settings.cycleLengthDays -> SettingsValidationError.PeriodTooLong
        settings.lutealPhaseDurationDays >= settings.cycleLengthDays -> SettingsValidationError.LutealTooLong
        else -> null
    }
}

enum class SettingsValidationError { PositiveWholeNumber, PeriodTooLong, LutealTooLong }

class InvalidSettingsException(val validationError: SettingsValidationError) :
    IllegalArgumentException(validationError.name)
