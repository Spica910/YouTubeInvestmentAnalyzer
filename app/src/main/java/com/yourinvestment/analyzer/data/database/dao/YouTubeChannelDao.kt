package com.yourinvestment.analyzer.data.database.dao

import androidx.room.*
import com.yourinvestment.analyzer.data.database.entities.YouTubeChannelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface YouTubeChannelDao {
    @Query("SELECT * FROM youtube_channels ORDER BY credibilityScore DESC")
    fun getTrackedChannels(): Flow<List<YouTubeChannelEntity>>
    
    @Query("SELECT * FROM youtube_channels ORDER BY credibilityScore DESC")
    fun getAllChannels(): Flow<List<YouTubeChannelEntity>>
    
    @Query("SELECT * FROM youtube_channels WHERE channelId = :channelId")
    suspend fun getChannelById(channelId: String): YouTubeChannelEntity?
    
    @Query("SELECT * FROM youtube_channels WHERE channelId = :channelId")
    fun observeChannelById(channelId: String): Flow<YouTubeChannelEntity?>
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChannel(channel: YouTubeChannelEntity)
    
    @Transaction
    suspend fun upsertChannel(channel: YouTubeChannelEntity) {
        val existing = getChannelById(channel.channelId)
        if (existing == null) {
            insertChannel(channel)
        } else {
            updateChannel(channel.copy(
                createdAt = existing.createdAt  // 생성 시간 유지
            ))
        }
    }
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<YouTubeChannelEntity>)
    
    @Update
    suspend fun updateChannel(channel: YouTubeChannelEntity)
    
    @Query("UPDATE youtube_channels SET isTracked = :isTracked WHERE channelId = :channelId")
    suspend fun updateTrackedStatus(channelId: String, isTracked: Boolean)
    
    @Query("UPDATE youtube_channels SET credibilityScore = :score, updatedAt = :timestamp WHERE channelId = :channelId")
    suspend fun updateCredibilityScore(channelId: String, score: Double, timestamp: Long = System.currentTimeMillis())
    
    @Delete
    suspend fun deleteChannelEntity(channel: YouTubeChannelEntity)
    
    @Query("DELETE FROM youtube_channels WHERE channelId = :channelId")
    suspend fun deleteChannel(channelId: String)
    
    @Query("DELETE FROM youtube_channels WHERE isTracked = 0 AND updatedAt < :timestamp")
    suspend fun deleteUntrackedOldChannels(timestamp: Long)
}