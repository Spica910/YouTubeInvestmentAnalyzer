package com.yourinvestment.analyzer.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "youtube_channels")
data class YouTubeChannelEntity(
    @PrimaryKey
    val channelId: String,
    val channelName: String,
    val description: String?,
    val subscriberCount: Long,
    val videoCount: Long,
    val thumbnailUrl: String?,
    val credibilityScore: Double = 0.0,
    val analysisCount: Int = 0,
    val isTracked: Boolean = false,
    val lastAnalyzedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)