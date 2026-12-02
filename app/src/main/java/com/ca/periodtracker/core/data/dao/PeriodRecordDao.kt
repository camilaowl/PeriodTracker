package com.ca.periodtracker.core.data.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.ca.periodtracker.core.data.entity.PeriodRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodRecordDao {
    @Query("SELECT * FROM period_records ORDER BY start_epoch_day DESC, id DESC")
    fun observeAll(): Flow<List<PeriodRecordEntity>>

    @Query("SELECT * FROM period_records ORDER BY start_epoch_day DESC, id DESC")
    suspend fun getAll(): List<PeriodRecordEntity>

    @Query("SELECT * FROM period_records WHERE id = :id")
    suspend fun getById(id: Long): PeriodRecordEntity?

    @Insert
    suspend fun insert(record: PeriodRecordEntity): Long

    @Update
    suspend fun update(record: PeriodRecordEntity): Int

    @Query("DELETE FROM period_records WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
