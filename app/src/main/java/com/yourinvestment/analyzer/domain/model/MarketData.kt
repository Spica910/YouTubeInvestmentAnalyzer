package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class MarketData(
    val symbol: String,
    val name: String,
    val assetType: AssetType,
    val currentPrice: Double,
    val previousClose: Double,
    val dayChange: Double,
    val dayChangePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val volume: Long,
    val marketCap: Double?,
    val pe: Double?,
    val eps: Double?,
    val beta: Double?,
    val fiftyTwoWeekHigh: Double,
    val fiftyTwoWeekLow: Double,
    val movingAverage50: Double?,
    val movingAverage200: Double?,
    val rsi: Double?,
    val lastUpdated: LocalDateTime
)

data class MarketTrend(
    val name: String,
    val description: String,
    val trendType: TrendType,
    val strength: TrendStrength,
    val affectedAssets: List<String>,
    val startDate: LocalDateTime,
    val expectedDuration: String?
)

enum class TrendType {
    BULLISH,
    BEARISH,
    SIDEWAYS,
    VOLATILE
}

enum class TrendStrength {
    STRONG,
    MODERATE,
    WEAK
}