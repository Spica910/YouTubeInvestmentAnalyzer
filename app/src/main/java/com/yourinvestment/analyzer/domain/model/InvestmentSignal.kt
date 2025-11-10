package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class InvestmentSignal(
    val id: String,
    val symbol: String,
    val name: String,
    val signalType: SignalType,
    val strength: SignalStrength,
    val targetPrice: Double?,
    val stopLoss: Double?,
    val timeframe: String,
    val confidence: Float,
    val reasoning: String,
    val sourceVideoId: String?,
    val sourceChannelId: String?,
    val createdAt: LocalDateTime,
    val expiresAt: LocalDateTime?
)

enum class SignalType {
    BUY,
    SELL,
    HOLD,
    WATCH
}

enum class SignalStrength {
    STRONG,
    MODERATE,
    WEAK
}