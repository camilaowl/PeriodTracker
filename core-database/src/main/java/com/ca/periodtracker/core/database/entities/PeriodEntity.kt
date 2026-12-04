package com.ca.periodtracker.core.database.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.ca.domain.model.Period
import java.time.LocalDate

@Entity(tableName = "period_records", indices = [Index(value = ["start_date"], unique = true)])
data class PeriodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "start_date")
    val startDate: String,
    @ColumnInfo(name = "end_date")
    val endDate: String? = null,
)

fun PeriodEntity.toModel(): Period = Period(
    id = id,
    startDate = LocalDate.parse(startDate),
    endDate = endDate?.let(LocalDate::parse),
)

fun Period.toEntity(): PeriodEntity = PeriodEntity(
    id = id,
    startDate = startDate.toString(),
    endDate = endDate?.toString(),
)
