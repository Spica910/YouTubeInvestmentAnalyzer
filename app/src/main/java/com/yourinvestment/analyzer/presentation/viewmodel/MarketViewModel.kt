package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.api.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MarketViewModel(
    private val marketDataService: MarketDataService,
    private val portfolioDao: com.yourinvestment.analyzer.data.database.dao.PortfolioDao
) : ViewModel() {
    
    private val _selectedTab = MutableStateFlow(MarketTab.INDICES)
    val selectedTab: StateFlow<MarketTab> = _selectedTab.asStateFlow()
    
    val marketIndices = marketDataService.getMarketIndices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    // Get watchlist symbols from portfolio database
    private val watchlistSymbols = portfolioDao.getWatchlist()
        .map { watchlistItems ->
            if (watchlistItems.isEmpty()) {
                // Default stocks if no watchlist exists
                listOf("AAPL", "GOOGL", "MSFT", "AMZN", "TSLA", "NVDA")
            } else {
                watchlistItems.filter { it.assetType == "STOCK" }.map { it.symbol }
            }
        }
    
    val stockPrices = watchlistSymbols
        .flatMapLatest { symbols ->
            marketDataService.getStockPrices(symbols)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val cryptoPrices = marketDataService.getCryptoPrices()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val forexRates = marketDataService.getForexRates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    private val _selectedStock = MutableStateFlow<DetailedQuote?>(null)
    val selectedStock: StateFlow<DetailedQuote?> = _selectedStock.asStateFlow()
    
    private val _isLoadingDetails = MutableStateFlow(false)
    val isLoadingDetails: StateFlow<Boolean> = _isLoadingDetails.asStateFlow()
    
    fun selectTab(tab: MarketTab) {
        _selectedTab.value = tab
    }
    
    fun addToWatchlist(symbol: String, name: String = "", assetType: String = "STOCK") {
        viewModelScope.launch {
            portfolioDao.insertWatchlistItem(
                com.yourinvestment.analyzer.data.database.entities.WatchlistItemEntity(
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
    
    fun loadStockDetails(symbol: String) {
        viewModelScope.launch {
            _isLoadingDetails.value = true
            try {
                val details = marketDataService.getDetailedQuote(symbol)
                _selectedStock.value = details
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingDetails.value = false
            }
        }
    }
    
    fun clearSelectedStock() {
        _selectedStock.value = null
    }
}

enum class MarketTab {
    INDICES,
    STOCKS,
    CRYPTO,
    FOREX
}