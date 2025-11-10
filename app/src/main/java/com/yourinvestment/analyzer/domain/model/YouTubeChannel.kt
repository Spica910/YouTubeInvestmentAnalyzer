package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class YouTubeChannel(
    val id: String,
    val title: String,
    val description: String,
    val customUrl: String?,
    val publishedAt: LocalDateTime,
    val thumbnailUrl: String,
    val subscriberCount: Long,
    val videoCount: Long,
    val viewCount: Long,
    val country: String?,
    val keywords: List<String> = emptyList(),
    val isTracked: Boolean = false,
    val lastSyncedAt: LocalDateTime? = null
)