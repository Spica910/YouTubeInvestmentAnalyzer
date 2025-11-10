package com.yourinvestment.analyzer.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "portfolio_holdings")
data class PortfolioHoldingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val symbol: String,
    val name: String,
    val assetType: String, // STOCK, CRYPTO, ETF, etc.
    val quantity: Double,
    val averagePrice: Double,
    val currentPrice: Double = 0.0,
    val totalValue: Double = 0.0,
    val profitLoss: Double = 0.0,
    val profitLossPercent: Double = 0.0,
    val notes: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_transactions")
data class PortfolioTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val holdingId: Long,
    val type: String, // BUY, SELL, DIVIDEND
    val symbol: String,
    val quantity: Double,
    val price: Double,
    val fees: Double = 0.0,
    val total: Double,
    val notes: String? = null,
    val transactionDate: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_watchlist")
data class WatchlistItemEntity(
    @PrimaryKey
    val symbol: String,
    val name: String,
    val assetType: String,
    val targetPrice: Double? = null,
    val alertPrice: Double? = null,
    val notes: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_performance")
data class PortfolioPerformanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long,
    val totalValue: Double,
    val dayChange: Double,
    val dayChangePercent: Double,
    val totalProfitLoss: Double,
    val totalProfitLossPercent: Double,
    val bestPerformer: String? = null,
    val worstPerformer: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)