package com.ca.periodtracker.core.model

data class UserSettings(
    val periodDurationDays: Int = 5,
    val cycleLengthDays: Int = 28,
    val lutealPhaseDurationDays: Int = 14,
) {
    fun value(parameter: SettingParameter): Int = when (parameter) {
        SettingParameter.PeriodDuration -> periodDurationDays
        SettingParameter.CycleLength -> cycleLengthDays
        SettingParameter.LutealPhase -> lutealPhaseDurationDays
    }

    fun withValue(parameter: SettingParameter, value: Int): UserSettings = when (parameter) {
        SettingParameter.PeriodDuration -> copy(periodDurationDays = value)
        SettingParameter.CycleLength -> copy(cycleLengthDays = value)
        SettingParameter.LutealPhase -> copy(lutealPhaseDurationDays = value)
    }
}

enum class SettingParameter { PeriodDuration, CycleLength, LutealPhase }
