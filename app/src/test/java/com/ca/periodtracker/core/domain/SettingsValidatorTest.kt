package com.ca.periodtracker.core.domain

import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import org.junit.Assert.*
import org.junit.Test

class SettingsValidatorTest {
    @Test fun `defaults and each valid update are independent`() {
        val defaults = UserSettings()
        assertEquals(UserSettings(5, 28, 14), defaults)
        SettingParameter.entries.forEach { parameter ->
            val updated = defaults.withValue(parameter, defaults.value(parameter) + 1)
            assertNull(SettingsValidator.validate(updated))
            assertEquals(defaults.value(parameter) + 1, updated.value(parameter))
        }
    }

    @Test fun `numeric input rejects non whole positive values and overflow`() {
        listOf("", " ", "0", "-1", "1.5", "1e2", "+5", "five", "2147483648").forEach {
            assertNull(it, SettingsValidator.parseDays(it))
        }
        assertEquals(5, SettingsValidator.parseDays(" 5 "))
        assertEquals(Int.MAX_VALUE, SettingsValidator.parseDays(Int.MAX_VALUE.toString()))
    }

    @Test fun `all parameters must be positive`() {
        SettingParameter.entries.forEach { parameter ->
            listOf(0, -1, Int.MIN_VALUE).forEach { value ->
                assertEquals(SettingsValidationError.PositiveWholeNumber,
                    SettingsValidator.validate(UserSettings().withValue(parameter, value)))
            }
        }
    }

    @Test fun `both durations must be strictly below cycle length`() {
        assertEquals(SettingsValidationError.PeriodTooLong, SettingsValidator.validate(UserSettings(28, 28, 14)))
        assertEquals(SettingsValidationError.PeriodTooLong, SettingsValidator.validate(UserSettings(29, 28, 14)))
        assertEquals(SettingsValidationError.LutealTooLong, SettingsValidator.validate(UserSettings(5, 28, 28)))
        assertEquals(SettingsValidationError.LutealTooLong, SettingsValidator.validate(UserSettings(5, 14, 14)))
        assertNull(SettingsValidator.validate(UserSettings(1, 2, 1)))
        assertEquals(1, UserSettings(1, 2, 1).let { it.cycleLengthDays - it.lutealPhaseDurationDays })
        assertNull(SettingsValidator.validate(UserSettings(1, Int.MAX_VALUE, 1)))
    }
}
