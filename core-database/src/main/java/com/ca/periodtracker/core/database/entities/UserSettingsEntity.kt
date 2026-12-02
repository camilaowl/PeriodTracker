package com.ca.periodtracker.core.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.ca.periodtracker.core.model.UserSettings

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val periodDurationDays: Int = 5,
    val cycleLengthDays: Int = 28,
    val lutealPhaseDurationDays: Int = 14,
)

fun UserSettingsEntity.toDomain() = UserSettings(periodDurationDays, cycleLengthDays, lutealPhaseDurationDays)
fun UserSettings.toEntity() = UserSettingsEntity(1, periodDurationDays, cycleLengthDays, lutealPhaseDurationDays)
