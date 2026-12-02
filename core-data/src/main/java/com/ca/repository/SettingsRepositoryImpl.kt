package com.ca.repository

import androidx.room3.withWriteTransaction
import com.ca.periodtracker.core.database.PeriodTrackerDatabase
import com.ca.periodtracker.core.database.UserSettingsDao
import com.ca.periodtracker.core.database.entities.UserSettingsEntity
import com.ca.periodtracker.core.database.entities.toDomain
import com.ca.periodtracker.core.database.entities.toEntity
import com.ca.periodtracker.core.domain.InvalidSettingsException
import com.ca.periodtracker.feature.settings.domain.SettingsRepository
import com.ca.periodtracker.core.domain.SettingsValidator
import com.ca.periodtracker.core.model.SettingParameter
import com.ca.periodtracker.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val database: PeriodTrackerDatabase,
    private val dao: UserSettingsDao,
) : SettingsRepository {
    override fun observeSettings(): Flow<UserSettings> = flow {
        getSettings()
        emitAll(dao.observe().map { requireNotNull(it).toDomain() })
    }

    override suspend fun getSettings(): UserSettings = database.withWriteTransaction {
        dao.insertDefault(UserSettingsEntity())
        requireNotNull(dao.get()).toDomain()
    }

    override suspend fun update(parameter: SettingParameter, days: Int): UserSettings = database.withWriteTransaction {
        dao.insertDefault(UserSettingsEntity())
        val next = requireNotNull(dao.get()).toDomain().withValue(parameter, days)
        SettingsValidator.validate(next)?.let { throw InvalidSettingsException(it) }
        check(dao.update(next.toEntity()) == 1)
        next
    }
}
