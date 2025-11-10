package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.presentation.ui.components.ChartData
import com.yourinvestment.analyzer.presentation.ui.theme.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: AnalysisRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
    
    init {
        loadDashboardData()
    }
    
    private fun loadDashboardData() {
        viewModelScope.launch {
            // Load sentiment distribution
            repository.getRecentVideoAnalyses(100).collect { analyses ->
                val sentimentCounts = analyses.groupBy { it.sentiment ?: "NEUTRAL" }
                    .mapValues { it.value.size }
                
                val sentimentData = listOf(
                    ChartData(
                        "Positive",
                        sentimentCounts["POSITIVE"]?.toFloat() ?: 0f,
                        PositiveGreen
                    ),
                    ChartData(
                        "Negative",
                        sentimentCounts["NEGATIVE"]?.toFloat() ?: 0f,
                        NegativeRed
                    ),
                    ChartData(
                        "Neutral",
                        sentimentCounts["NEUTRAL"]?.toFloat() ?: 0f,
                        NeutralGray
                    )
                )
                
                // Load signal distribution
                repository.getLatestInvestmentSignals(50).collect { signals ->
                    val signalCounts = signals.groupBy { it.signalType }
                        .mapValues { it.value.size }
                    
                    val signalData = listOf(
                        ChartData(
                            "Buy",
                            signalCounts["BUY"]?.toFloat() ?: 0f,
                            PositiveGreen
                        ),
                        ChartData(
                            "Sell",
                            signalCounts["SELL"]?.toFloat() ?: 0f,
                            NegativeRed
                        ),
                        ChartData(
                            "Hold",
                            signalCounts["HOLD"]?.toFloat() ?: 0f,
                            WarningOrange
                        )
                    )
                    
                    // Calculate confidence trend
                    val confidenceTrend = signals
                        .sortedBy { it.createdAt }
                        .takeLast(10)
                        .mapIndexed { index, signal ->
                            "Day ${index + 1}" to (signal.confidence * 100).toFloat()
                        }
                    
                    // Asset type distribution
                    val assetCounts = signals.groupBy { it.assetType }
                        .mapValues { it.value.size }
                    
                    val assetData = assetCounts.map { (type, count) ->
                        ChartData(
                            type,
                            count.toFloat(),
                            when (type) {
                                "STOCK" -> Purple40
                                "CRYPTO" -> Pink40
                                "FOREX" -> PurpleGrey40
                                else -> NeutralGray
                            }
                        )
                    }
                    
                    // Calculate statistics
                    val avgConfidence = signals.map { it.confidence }.average()
                    val highConfidenceCount = signals.count { it.confidence >= 0.8 }
                    val totalAnalyses = analyses.size
                    val clickbaitRate = analyses.count { it.isClickbait }.toFloat() / 
                        totalAnalyses.coerceAtLeast(1)
                    
                    _uiState.update {
                        it.copy(
                            sentimentDistribution = sentimentData,
                            signalDistribution = signalData,
                            confidenceTrend = confidenceTrend,
                            assetTypeDistribution = assetData,
                            averageConfidence = avgConfidence,
                            highConfidenceSignals = highConfidenceCount,
                            totalAnalyses = totalAnalyses,
                            clickbaitRate = clickbaitRate
                        )
                    }
                }
            }
        }
    }
    
    fun refreshData() {
        loadDashboardData()
    }
}

data class DashboardUiState(
    val sentimentDistribution: List<ChartData> = emptyList(),
    val signalDistribution: List<ChartData> = emptyList(),
    val confidenceTrend: List<Pair<String, Float>> = emptyList(),
    val assetTypeDistribution: List<ChartData> = emptyList(),
    val averageConfidence: Double = 0.0,
    val highConfidenceSignals: Int = 0,
    val totalAnalyses: Int = 0,
    val clickbaitRate: Float = 0f
)