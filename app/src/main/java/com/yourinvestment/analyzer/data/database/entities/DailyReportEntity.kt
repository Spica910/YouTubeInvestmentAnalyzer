package com.yourinvestment.analyzer.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "daily_reports")
data class DailyReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val summary: String,
    val overallSentiment: String,
    val keyInsights: String,
    val recommendations: String,
    val createdAt: Long = System.currentTimeMillis()
)