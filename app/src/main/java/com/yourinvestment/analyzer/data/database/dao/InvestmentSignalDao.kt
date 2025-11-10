package com.yourinvestment.analyzer.data.database.dao

import androidx.room.*
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InvestmentSignalDao {
    @Query("SELECT * FROM investment_signals ORDER BY createdAt DESC LIMIT :limit")
    fun getLatestSignals(limit: Int): Flow<List<InvestmentSignalEntity>>
    
    @Query("SELECT * FROM investment_signals WHERE assetSymbol = :symbol ORDER BY createdAt DESC")
    fun getSignalsByAsset(symbol: String): Flow<List<InvestmentSignalEntity>>
    
    @Query("SELECT * FROM investment_signals WHERE signalType = :type ORDER BY createdAt DESC")
    fun getSignalsByType(type: String): Flow<List<InvestmentSignalEntity>>
    
    @Query("SELECT * FROM investment_signals WHERE confidence >= :minConfidence ORDER BY confidence DESC")
    fun getHighConfidenceSignals(minConfidence: Double): Flow<List<InvestmentSignalEntity>>
    
    @Query("SELECT * FROM investment_signals WHERE createdAt >= :startTime AND createdAt <= :endTime ORDER BY createdAt DESC")
    fun getSignalsInTimeRange(startTime: Long, endTime: Long): Flow<List<InvestmentSignalEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignal(signal: InvestmentSignalEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignals(signals: List<InvestmentSignalEntity>)
    
    @Update
    suspend fun updateSignal(signal: InvestmentSignalEntity)
    
    @Delete
    suspend fun deleteSignal(signal: InvestmentSignalEntity)
    
    @Query("DELETE FROM investment_signals WHERE createdAt < :timestamp")
    suspend fun deleteOldSignals(timestamp: Long)
}