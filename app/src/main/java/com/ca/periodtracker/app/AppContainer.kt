package com.ca.periodtracker.app

import android.content.Context
import com.ca.periodtracker.core.database.DatabaseProvider
import com.ca.periodtracker.feature.cycletracking.data.RoomPeriodRepository
import com.ca.periodtracker.feature.cycletracking.domain.PeriodRepository

class AppContainer(context: Context) {
    val periodRepository: PeriodRepository by lazy {
        RoomPeriodRepository(DatabaseProvider.get(context.applicationContext))
    }
}
