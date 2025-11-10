package com.yourinvestment.analyzer.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

data class DailyReport(
    val id: String,
    val date: LocalDate,
    val marketSummary: MarketSummary,
    val topSignals: List<InvestmentSignal>,
    val portfolioPerformance: PortfolioPerformance,
    val watchlistAlerts: List<WatchlistAlert>,
    val trendingTopics: List<TrendingTopic>,
    val videoHighlights: List<VideoHighlight>,
    val generatedAt: LocalDateTime
)

data class MarketSummary(
    val overallSentiment: SentimentScore,
    val majorIndices: List<IndexPerformance>,
    val sectorPerformance: Map<String, Double>,
    val topGainers: List<AssetPerformance>,
    val topLosers: List<AssetPerformance>,
    val unusualVolume: List<AssetPerformance>
)

data class IndexPerformance(
    val symbol: String,
    val name: String,
    val value: Double,
    val change: Double,
    val changePercent: Double
)

data class AssetPerformance(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val volume: Long
)

data class PortfolioPerformance(
    val totalValue: Double,
    val dayChange: Double,
    val dayChangePercent: Double,
    val weekChange: Double,
    val weekChangePercent: Double,
    val monthChange: Double,
    val monthChangePercent: Double,
    val topPerformers: List<PortfolioHolding>,
    val worstPerformers: List<PortfolioHolding>
)

data class WatchlistAlert(
    val symbol: String,
    val name: String,
    val alertType: AlertType,
    val message: String,
    val triggeredAt: LocalDateTime
)

enum class AlertType {
    PRICE_TARGET,
    STOP_LOSS,
    VOLUME_SPIKE,
    NEWS_EVENT,
    TECHNICAL_SIGNAL,
    FUNDAMENTAL_CHANGE
}

data class TrendingTopic(
    val topic: String,
    val mentionCount: Int,
    val sentiment: SentimentScore,
    val relatedAssets: List<String>,
    val topChannels: List<String>
)

data class VideoHighlight(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val keyInsight: String,
    val relevanceScore: Float
)