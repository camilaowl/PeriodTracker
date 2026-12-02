package com.ca.periodtracker.core.data.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.ca.periodtracker.core.model.PeriodRecord
import java.time.LocalDate

@Entity(tableName = "period_records")
data class PeriodRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "start_epoch_day")
    val startEpochDay: Long,
    @ColumnInfo(name = "end_epoch_day")
    val endEpochDay: Long? = null,
)

fun PeriodRecordEntity.toDomain(): PeriodRecord = PeriodRecord(
    id = id,
    startDate = LocalDate.ofEpochDay(startEpochDay),
    endDate = endEpochDay?.let(LocalDate::ofEpochDay),
)

fun PeriodRecord.toEntity(): PeriodRecordEntity = PeriodRecordEntity(
    id = id,
    startEpochDay = startDate.toEpochDay(),
    endEpochDay = endDate?.toEpochDay(),
)
