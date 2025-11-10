package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.database.entities.DailyReportEntity
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.data.service.MarketDataService
import com.yourinvestment.analyzer.data.service.MarketIndex
import com.yourinvestment.analyzer.data.service.MarketStatus
import com.yourinvestment.analyzer.domain.usecase.GenerateDailyReportUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel(
    private val analysisRepository: AnalysisRepository,
    private val generateDailyReportUseCase: GenerateDailyReportUseCase,
    private val marketDataService: MarketDataService
) : ViewModel() {
    
    private val _isGeneratingReport = MutableStateFlow(false)
    val isGeneratingReport: StateFlow<Boolean> = _isGeneratingReport.asStateFlow()
    
    private val _dailyReport = MutableStateFlow<DailyReportEntity?>(null)
    val dailyReport: StateFlow<DailyReportEntity?> = _dailyReport.asStateFlow()
    
    private val _latestSignals = MutableStateFlow<List<InvestmentSignalEntity>>(emptyList())
    val latestSignals: StateFlow<List<InvestmentSignalEntity>> = _latestSignals.asStateFlow()
    
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()
    
    // 마켓 데이터 상태
    val marketIndices: StateFlow<List<MarketIndex>> = 
        marketDataService.getMarketIndices().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    val marketStatus: StateFlow<MarketStatus> = 
        marketDataService.getMarketStatus().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MarketStatus(false, "")
        )
    
    init {
        loadDailyReport()
        loadLatestSignals()
        loadMarketData()
    }
    
    private fun loadDailyReport() {
        viewModelScope.launch {
            analysisRepository.getTodayReport()
                .distinctUntilChanged()
                .collect { report ->
                    _dailyReport.value = report
                }
        }
    }

    private fun loadLatestSignals() {
        viewModelScope.launch {
            analysisRepository.getLatestInvestmentSignals(5)
                .distinctUntilChanged()
                .collect { signals ->
                    _latestSignals.value = signals
                }
        }
    }
    
    private fun loadMarketData() {
        viewModelScope.launch {
            marketDataService.refreshMarketData()
        }
    }
    
    fun generateDailyReport() {
        viewModelScope.launch {
            _isGeneratingReport.value = true
            try {
                val report = generateDailyReportUseCase()
                _dailyReport.value = report
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isGeneratingReport.value = false
            }
        }
    }
    
    fun refreshData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                loadDailyReport()
                loadLatestSignals()
                loadMarketData()
            } finally {
                _isRefreshing.value = false
            }
        }
    }
    
    fun deleteSignal(signal: InvestmentSignalEntity) {
        viewModelScope.launch {
            analysisRepository.deleteInvestmentSignal(signal)
            // Refresh the list after deletion
            loadLatestSignals()
        }
    }
}