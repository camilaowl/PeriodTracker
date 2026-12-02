package com.ca.periodtracker.core.database.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val periodDurationDays: Int = 5,
    val cycleLengthDays: Int = 28,
    val lutealPhaseDurationDays: Int = 14,
)
