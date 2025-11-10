package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class VideoAnalysis(
    val id: String,
    val videoId: String,
    val videoTitle: String,
    val channelId: String,
    val channelTitle: String,
    val analysisType: AnalysisType,
    val sentiment: SentimentResult,
    val keyTopics: List<String>,
    val investmentSignals: List<InvestmentSignal>,
    val summary: String,
    val confidence: Float,
    val analyzedAt: LocalDateTime,
    val rawTranscript: String? = null
)

enum class AnalysisType {
    STOCK_ANALYSIS,
    CRYPTO_ANALYSIS,
    FOREX_ANALYSIS,
    COMMODITY_ANALYSIS,
    GENERAL_MARKET,
    EDUCATIONAL
}

data class SentimentResult(
    val overall: SentimentScore,
    val bullish: Float,
    val bearish: Float,
    val neutral: Float
)

enum class SentimentScore {
    VERY_BULLISH,
    BULLISH,
    NEUTRAL,
    BEARISH,
    VERY_BEARISH
}