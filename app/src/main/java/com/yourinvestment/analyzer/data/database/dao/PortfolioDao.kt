package com.yourinvestment.analyzer.data.database.dao

import androidx.room.*
import com.yourinvestment.analyzer.data.database.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PortfolioDao {
    // Holdings
    @Query("SELECT * FROM portfolio_holdings ORDER BY totalValue DESC")
    fun getAllHoldings(): Flow<List<PortfolioHoldingEntity>>
    
    @Query("SELECT * FROM portfolio_holdings WHERE symbol = :symbol")
    suspend fun getHoldingBySymbol(symbol: String): PortfolioHoldingEntity?
    
    @Query("SELECT SUM(totalValue) FROM portfolio_holdings")
    fun getTotalPortfolioValue(): Flow<Double?>
    
    @Query("SELECT SUM(profitLoss) FROM portfolio_holdings")
    fun getTotalProfitLoss(): Flow<Double?>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolding(holding: PortfolioHoldingEntity): Long
    
    @Update
    suspend fun updateHolding(holding: PortfolioHoldingEntity)
    
    @Delete
    suspend fun deleteHolding(holding: PortfolioHoldingEntity)
    
    @Query("UPDATE portfolio_holdings SET currentPrice = :price, totalValue = quantity * :price, profitLoss = (quantity * :price) - (quantity * averagePrice), profitLossPercent = ((:price - averagePrice) / averagePrice) * 100, updatedAt = :timestamp WHERE symbol = :symbol")
    suspend fun updateHoldingPrice(symbol: String, price: Double, timestamp: Long = System.currentTimeMillis())
    
    // Transactions
    @Query("SELECT * FROM portfolio_transactions WHERE holdingId = :holdingId ORDER BY transactionDate DESC")
    fun getTransactionsByHolding(holdingId: Long): Flow<List<PortfolioTransactionEntity>>
    
    @Query("SELECT * FROM portfolio_transactions ORDER BY transactionDate DESC LIMIT :limit")
    fun getRecentTransactions(limit: Int): Flow<List<PortfolioTransactionEntity>>
    
    @Insert
    suspend fun insertTransaction(transaction: PortfolioTransactionEntity): Long
    
    @Delete
    suspend fun deleteTransaction(transaction: PortfolioTransactionEntity)
    
    // Watchlist
    @Query("SELECT * FROM portfolio_watchlist ORDER BY addedAt DESC")
    fun getWatchlist(): Flow<List<WatchlistItemEntity>>
    
    @Query("SELECT * FROM portfolio_watchlist WHERE symbol = :symbol")
    suspend fun getWatchlistItem(symbol: String): WatchlistItemEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchlistItem(item: WatchlistItemEntity)
    
    @Delete
    suspend fun deleteWatchlistItem(item: WatchlistItemEntity)
    
    @Query("DELETE FROM portfolio_watchlist WHERE symbol = :symbol")
    suspend fun removeFromWatchlist(symbol: String)
    
    // Performance
    @Query("SELECT * FROM portfolio_performance ORDER BY date DESC LIMIT :days")
    fun getPerformanceHistory(days: Int): Flow<List<PortfolioPerformanceEntity>>
    
    @Query("SELECT * FROM portfolio_performance WHERE date = :date LIMIT 1")
    suspend fun getPerformanceByDate(date: Long): PortfolioPerformanceEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPerformance(performance: PortfolioPerformanceEntity)
    
    @Query("DELETE FROM portfolio_performance WHERE date < :cutoffDate")
    suspend fun deleteOldPerformance(cutoffDate: Long)
}