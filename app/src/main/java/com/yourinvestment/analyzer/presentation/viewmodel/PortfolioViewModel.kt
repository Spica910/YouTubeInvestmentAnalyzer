package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.api.MarketDataService
import com.yourinvestment.analyzer.data.database.dao.PortfolioDao
import com.yourinvestment.analyzer.data.database.entities.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PortfolioViewModel(
    private val portfolioDao: PortfolioDao,
    private val marketDataService: MarketDataService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(PortfolioUiState())
    val uiState: StateFlow<PortfolioUiState> = _uiState.asStateFlow()
    
    val holdings = portfolioDao.getAllHoldings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val totalValue = portfolioDao.getTotalPortfolioValue()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )
    
    val totalProfitLoss = portfolioDao.getTotalProfitLoss()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )
    
    val watchlist = portfolioDao.getWatchlist()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val recentTransactions = portfolioDao.getRecentTransactions(10)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val performanceHistory = portfolioDao.getPerformanceHistory(30)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    init {
        updatePrices()
    }
    
    fun addHolding(
        symbol: String,
        name: String,
        assetType: String,
        quantity: Double,
        price: Double,
        notes: String?
    ) {
        viewModelScope.launch {
            val existingHolding = portfolioDao.getHoldingBySymbol(symbol)
            
            if (existingHolding != null) {
                // Update existing holding with weighted average price
                val totalQuantity = existingHolding.quantity + quantity
                val totalCost = (existingHolding.quantity * existingHolding.averagePrice) + (quantity * price)
                val newAveragePrice = totalCost / totalQuantity
                
                portfolioDao.updateHolding(
                    existingHolding.copy(
                        quantity = totalQuantity,
                        averagePrice = newAveragePrice,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                
                // Add transaction
                portfolioDao.insertTransaction(
                    PortfolioTransactionEntity(
                        holdingId = existingHolding.id,
                        type = "BUY",
                        symbol = symbol,
                        quantity = quantity,
                        price = price,
                        total = quantity * price,
                        transactionDate = System.currentTimeMillis()
                    )
                )
            } else {
                // Create new holding
                val holdingId = portfolioDao.insertHolding(
                    PortfolioHoldingEntity(
                        symbol = symbol,
                        name = name,
                        assetType = assetType,
                        quantity = quantity,
                        averagePrice = price,
                        currentPrice = price,
                        totalValue = quantity * price,
                        notes = notes
                    )
                )
                
                // Add transaction
                portfolioDao.insertTransaction(
                    PortfolioTransactionEntity(
                        holdingId = holdingId,
                        type = "BUY",
                        symbol = symbol,
                        quantity = quantity,
                        price = price,
                        total = quantity * price,
                        transactionDate = System.currentTimeMillis()
                    )
                )
            }
            
            updatePrices()
        }
    }
    
    fun sellHolding(
        symbol: String,
        quantity: Double,
        price: Double
    ) {
        viewModelScope.launch {
            val holding = portfolioDao.getHoldingBySymbol(symbol) ?: return@launch
            
            if (quantity >= holding.quantity) {
                // Sell all
                portfolioDao.deleteHolding(holding)
            } else {
                // Partial sell
                portfolioDao.updateHolding(
                    holding.copy(
                        quantity = holding.quantity - quantity,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            
            // Add transaction
            portfolioDao.insertTransaction(
                PortfolioTransactionEntity(
                    holdingId = holding.id,
                    type = "SELL",
                    symbol = symbol,
                    quantity = quantity,
                    price = price,
                    total = quantity * price,
                    transactionDate = System.currentTimeMillis()
                )
            )
            
            updatePrices()
        }
    }
    
    fun addToWatchlist(symbol: String, name: String, assetType: String) {
        viewModelScope.launch {
            portfolioDao.insertWatchlistItem(
                WatchlistItemEntity(
                    symbol = symbol,
                    name = name,
                    assetType = assetType
                )
            )
        }
    }
    
    fun removeFromWatchlist(symbol: String) {
        viewModelScope.launch {
            portfolioDao.removeFromWatchlist(symbol)
        }
    }
    
    fun setAlertPrice(symbol: String, price: Double) {
        viewModelScope.launch {
            val item = portfolioDao.getWatchlistItem(symbol) ?: return@launch
            portfolioDao.insertWatchlistItem(
                item.copy(alertPrice = price)
            )
        }
    }
    
    fun setTargetPrice(symbol: String, price: Double) {
        viewModelScope.launch {
            val item = portfolioDao.getWatchlistItem(symbol) ?: return@launch
            portfolioDao.insertWatchlistItem(
                item.copy(targetPrice = price)
            )
        }
    }
    
    private fun updatePrices() {
        viewModelScope.launch {
            holdings.value.forEach { holding ->
                try {
                    val quote = marketDataService.getDetailedQuote(holding.symbol)
                    portfolioDao.updateHoldingPrice(holding.symbol, quote.price)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            // Update daily performance
            val currentHoldings = holdings.value
            val totalVal = currentHoldings.sumOf { it.totalValue }
            val totalPL = currentHoldings.sumOf { it.profitLoss }
            val totalPLPercent = if (totalVal > 0) (totalPL / (totalVal - totalPL)) * 100 else 0.0
            
            val bestPerformer = currentHoldings.maxByOrNull { it.profitLossPercent }?.symbol
            val worstPerformer = currentHoldings.minByOrNull { it.profitLossPercent }?.symbol
            
            val today = System.currentTimeMillis() / (1000 * 60 * 60 * 24) * (1000 * 60 * 60 * 24)
            val yesterdayPerformance = portfolioDao.getPerformanceByDate(today - 86400000)
            
            val dayChange = yesterdayPerformance?.let { totalVal - it.totalValue } ?: 0.0
            val dayChangePercent = yesterdayPerformance?.let { 
                if (it.totalValue > 0) (dayChange / it.totalValue) * 100 else 0.0 
            } ?: 0.0
            
            portfolioDao.insertPerformance(
                PortfolioPerformanceEntity(
                    date = today,
                    totalValue = totalVal,
                    dayChange = dayChange,
                    dayChangePercent = dayChangePercent,
                    totalProfitLoss = totalPL,
                    totalProfitLossPercent = totalPLPercent,
                    bestPerformer = bestPerformer,
                    worstPerformer = worstPerformer
                )
            )
        }
    }
    
    fun refreshPrices() {
        updatePrices()
    }
}

data class PortfolioUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedHolding: PortfolioHoldingEntity? = null,
    val showAddDialog: Boolean = false,
    val showSellDialog: Boolean = false
)