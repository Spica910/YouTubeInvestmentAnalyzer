package com.yourinvestment.analyzer.data.database.dao

import androidx.room.*
import com.yourinvestment.analyzer.data.database.entities.VideoAnalysisEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoAnalysisDao {
    @Query("SELECT * FROM video_analyses WHERE channelId = :channelId ORDER BY publishedAt DESC")
    fun getAnalysesByChannel(channelId: String): Flow<List<VideoAnalysisEntity>>
    
    @Query("SELECT * FROM video_analyses WHERE videoId = :videoId")
    suspend fun getAnalysisById(videoId: String): VideoAnalysisEntity?
    
    @Query("SELECT * FROM video_analyses ORDER BY analyzedAt DESC LIMIT :limit")
    fun getRecentAnalyses(limit: Int): Flow<List<VideoAnalysisEntity>>
    
    @Query("SELECT * FROM video_analyses WHERE sentiment = :sentiment ORDER BY publishedAt DESC")
    fun getAnalysesBySentiment(sentiment: String): Flow<List<VideoAnalysisEntity>>
    
    @Query("SELECT * FROM video_analyses WHERE isClickbait = 1 ORDER BY publishedAt DESC")
    fun getClickbaitVideos(): Flow<List<VideoAnalysisEntity>>
    
    @Query("SELECT * FROM video_analyses WHERE credibilityScore >= :minScore ORDER BY credibilityScore DESC")
    fun getHighCredibilityAnalyses(minScore: Double): Flow<List<VideoAnalysisEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: VideoAnalysisEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalyses(analyses: List<VideoAnalysisEntity>)
    
    @Update
    suspend fun updateAnalysis(analysis: VideoAnalysisEntity)
    
    @Delete
    suspend fun deleteAnalysis(analysis: VideoAnalysisEntity)
    
    @Query("DELETE FROM video_analyses WHERE analyzedAt < :timestamp")
    suspend fun deleteOldAnalyses(timestamp: Long)
    
    @Query("DELETE FROM video_analyses WHERE channelId = :channelId")
    suspend fun deleteAnalysesByChannel(channelId: String)
}