package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class YouTubeVideo(
    val id: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelTitle: String,
    val publishedAt: LocalDateTime,
    val thumbnailUrl: String,
    val viewCount: Long,
    val likeCount: Long,
    val commentCount: Long,
    val duration: String,
    val tags: List<String> = emptyList()
)