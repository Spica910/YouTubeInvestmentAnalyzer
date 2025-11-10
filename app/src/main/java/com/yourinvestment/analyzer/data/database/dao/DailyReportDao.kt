package com.yourinvestment.analyzer.data.database.dao

import androidx.room.*
import com.yourinvestment.analyzer.data.database.entities.DailyReportEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyReportDao {
    @Query("SELECT * FROM daily_reports WHERE date = :date LIMIT 1")
    fun getReportByDate(date: LocalDate): Flow<DailyReportEntity?>
    
    @Query("SELECT * FROM daily_reports ORDER BY date DESC LIMIT :limit")
    fun getRecentReports(limit: Int): Flow<List<DailyReportEntity>>
    
    @Query("SELECT * FROM daily_reports ORDER BY date DESC")
    fun getAllReports(): Flow<List<DailyReportEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: DailyReportEntity): Long
    
    @Update
    suspend fun updateReport(report: DailyReportEntity)
    
    @Delete
    suspend fun deleteReport(report: DailyReportEntity)
    
    @Query("DELETE FROM daily_reports WHERE date < :date")
    suspend fun deleteOldReports(date: LocalDate)
}