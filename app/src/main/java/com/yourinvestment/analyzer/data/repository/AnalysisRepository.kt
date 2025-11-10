package com.yourinvestment.analyzer.data.repository

import com.yourinvestment.analyzer.data.database.entities.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface AnalysisRepository {
    fun getTodayReport(): Flow<DailyReportEntity?>
    fun getRecentReports(limit: Int): Flow<List<DailyReportEntity>>
    suspend fun saveDailyReport(report: DailyReportEntity): Long
    
    fun getLatestInvestmentSignals(limit: Int): Flow<List<InvestmentSignalEntity>>
    fun getSignalsByAsset(symbol: String): Flow<List<InvestmentSignalEntity>>
    fun getHighConfidenceSignals(minConfidence: Double): Flow<List<InvestmentSignalEntity>>
    suspend fun saveInvestmentSignal(signal: InvestmentSignalEntity): Long
    suspend fun saveInvestmentSignals(signals: List<InvestmentSignalEntity>)
    suspend fun deleteInvestmentSignal(signal: InvestmentSignalEntity)
    
    fun getTrackedChannels(): Flow<List<YouTubeChannelEntity>>
    suspend fun getChannelById(channelId: String): YouTubeChannelEntity?
    suspend fun saveChannel(channel: YouTubeChannelEntity)
    suspend fun updateChannelTracking(channelId: String, isTracked: Boolean)
    suspend fun updateChannelCredibility(channelId: String, score: Double)
    suspend fun deleteChannel(channelId: String)
    
    fun getVideoAnalysesByChannel(channelId: String): Flow<List<VideoAnalysisEntity>>
    fun getRecentVideoAnalyses(limit: Int): Flow<List<VideoAnalysisEntity>>
    suspend fun saveVideoAnalysis(analysis: VideoAnalysisEntity)
    suspend fun saveVideoAnalyses(analyses: List<VideoAnalysisEntity>)
    suspend fun deleteVideoAnalysis(analysis: VideoAnalysisEntity)
    
    suspend fun cleanupOldData(daysToKeep: Int)
}