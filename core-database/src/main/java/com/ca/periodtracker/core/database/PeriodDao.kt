package com.ca.periodtracker.core.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.ca.periodtracker.core.database.entities.PeriodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PeriodDao {
    @Query("SELECT * FROM period_records ORDER BY start_date DESC, id DESC")
    fun observeAll(): Flow<List<PeriodEntity>>

    @Query("SELECT * FROM period_records ORDER BY start_date DESC, id DESC")
    suspend fun getAll(): List<PeriodEntity>

    @Query("SELECT * FROM period_records WHERE id = :id")
    suspend fun getById(id: Long): PeriodEntity?

    @Insert
    suspend fun insert(record: PeriodEntity): Long

    @Update
    suspend fun update(record: PeriodEntity): Int

    @Query("DELETE FROM period_records WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
