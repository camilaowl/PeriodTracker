package com.ca.periodtracker.app

import android.content.Context
import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.core.data.repository.RoomPeriodRepository
import com.ca.periodtracker.core.data.repository.RoomSettingsRepository
import com.ca.periodtracker.core.domain.CurrentDateSource
import com.ca.periodtracker.core.domain.PeriodRecordValidator
import com.ca.periodtracker.core.domain.PeriodRepository
import com.ca.periodtracker.core.domain.SettingsRepository

class AppContainer(context: Context) {
    private val database by lazy { DatabaseProvider.get(context.applicationContext) }
    val dateSource = CurrentDateSource()
    val periodRepository: PeriodRepository by lazy { RoomPeriodRepository(database, PeriodRecordValidator { dateSource.today.value }) }
    val settingsRepository: SettingsRepository by lazy { RoomSettingsRepository(database) }
}
