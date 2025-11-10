package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class Portfolio(
    val id: String,
    val name: String,
    val description: String?,
    val holdings: List<PortfolioHolding>,
    val totalValue: Double,
    val totalCost: Double,
    val unrealizedPnL: Double,
    val realizedPnL: Double,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

data class PortfolioHolding(
    val id: String,
    val portfolioId: String,
    val symbol: String,
    val name: String,
    val assetType: AssetType,
    val quantity: Double,
    val averageCost: Double,
    val currentPrice: Double,
    val marketValue: Double,
    val unrealizedPnL: Double,
    val unrealizedPnLPercent: Double,
    val lastUpdated: LocalDateTime
)

enum class AssetType {
    STOCK,
    CRYPTO,
    ETF,
    FOREX,
    COMMODITY,
    BOND,
    OPTION,
    OTHER
}