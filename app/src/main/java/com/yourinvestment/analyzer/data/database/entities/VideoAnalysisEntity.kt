package com.yourinvestment.analyzer.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "video_analyses",
    foreignKeys = [
        ForeignKey(
            entity = YouTubeChannelEntity::class,
            parentColumns = ["channelId"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("channelId")]
)
data class VideoAnalysisEntity(
    @PrimaryKey
    val videoId: String,
    val channelId: String,
    val title: String,
    val description: String?,
    val thumbnailUrl: String?,
    val publishedAt: Long,
    val duration: String?,
    val viewCount: Long,
    val likeCount: Long?,
    val commentCount: Long?,
    val transcript: String? = null, // 전사된 텍스트 또는 자막
    val analysisResult: String?,
    val sentiment: String?,
    val keyTopics: String?,
    val investmentMentions: String?,
    val credibilityScore: Double?,
    val isClickbait: Boolean = false,
    val analyzedAt: Long = System.currentTimeMillis()
)