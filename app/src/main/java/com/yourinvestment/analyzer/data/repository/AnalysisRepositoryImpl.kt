package com.yourinvestment.analyzer.data.repository

import com.yourinvestment.analyzer.data.database.dao.*
import com.yourinvestment.analyzer.data.database.entities.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class AnalysisRepositoryImpl(
    private val dailyReportDao: DailyReportDao,
    private val investmentSignalDao: InvestmentSignalDao,
    private val youTubeChannelDao: YouTubeChannelDao,
    private val videoAnalysisDao: VideoAnalysisDao
) : AnalysisRepository {
    
    override fun getTodayReport(): Flow<DailyReportEntity?> {
        return dailyReportDao.getReportByDate(LocalDate.now())
    }
    
    override fun getRecentReports(limit: Int): Flow<List<DailyReportEntity>> {
        return dailyReportDao.getRecentReports(limit)
    }
    
    override suspend fun saveDailyReport(report: DailyReportEntity): Long {
        return dailyReportDao.insertReport(report)
    }
    
    override fun getLatestInvestmentSignals(limit: Int): Flow<List<InvestmentSignalEntity>> {
        return investmentSignalDao.getLatestSignals(limit)
    }
    
    override fun getSignalsByAsset(symbol: String): Flow<List<InvestmentSignalEntity>> {
        return investmentSignalDao.getSignalsByAsset(symbol)
    }
    
    override fun getHighConfidenceSignals(minConfidence: Double): Flow<List<InvestmentSignalEntity>> {
        return investmentSignalDao.getHighConfidenceSignals(minConfidence)
    }
    
    override suspend fun saveInvestmentSignal(signal: InvestmentSignalEntity): Long {
        return investmentSignalDao.insertSignal(signal)
    }
    
    override suspend fun saveInvestmentSignals(signals: List<InvestmentSignalEntity>) {
        investmentSignalDao.insertSignals(signals)
    }
    
    override suspend fun deleteInvestmentSignal(signal: InvestmentSignalEntity) {
        investmentSignalDao.deleteSignal(signal)
    }
    
    override fun getTrackedChannels(): Flow<List<YouTubeChannelEntity>> {
        return youTubeChannelDao.getTrackedChannels()
    }
    
    override suspend fun getChannelById(channelId: String): YouTubeChannelEntity? {
        return youTubeChannelDao.getChannelById(channelId)
    }
    
    override suspend fun saveChannel(channel: YouTubeChannelEntity) {
        youTubeChannelDao.upsertChannel(channel)
    }
    
    override suspend fun updateChannelTracking(channelId: String, isTracked: Boolean) {
        youTubeChannelDao.updateTrackedStatus(channelId, isTracked)
    }
    
    override suspend fun updateChannelCredibility(channelId: String, score: Double) {
        youTubeChannelDao.updateCredibilityScore(channelId, score)
    }
    
    override suspend fun deleteChannel(channelId: String) {
        youTubeChannelDao.deleteChannel(channelId)
    }
    
    override fun getVideoAnalysesByChannel(channelId: String): Flow<List<VideoAnalysisEntity>> {
        return videoAnalysisDao.getAnalysesByChannel(channelId)
    }
    
    override fun getRecentVideoAnalyses(limit: Int): Flow<List<VideoAnalysisEntity>> {
        return videoAnalysisDao.getRecentAnalyses(limit)
    }
    
    override suspend fun saveVideoAnalysis(analysis: VideoAnalysisEntity) {
        videoAnalysisDao.insertAnalysis(analysis)
    }
    
    override suspend fun saveVideoAnalyses(analyses: List<VideoAnalysisEntity>) {
        videoAnalysisDao.insertAnalyses(analyses)
    }
    
    override suspend fun deleteVideoAnalysis(analysis: VideoAnalysisEntity) {
        videoAnalysisDao.deleteAnalysis(analysis)
    }
    
    override suspend fun cleanupOldData(daysToKeep: Int) {
        val cutoffDate = LocalDate.now().minusDays(daysToKeep.toLong())
        val cutoffTimestamp = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)
        
        dailyReportDao.deleteOldReports(cutoffDate)
        investmentSignalDao.deleteOldSignals(cutoffTimestamp)
        videoAnalysisDao.deleteOldAnalyses(cutoffTimestamp)
        youTubeChannelDao.deleteUntrackedOldChannels(cutoffTimestamp)
    }
}