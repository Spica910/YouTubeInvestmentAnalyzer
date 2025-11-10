package com.yourinvestment.analyzer.data.service

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDateTime
import java.time.LocalTime

data class MarketIndex(
    val symbol: String,
    val name: String,
    val value: Double,
    val change: Double,
    val changePercent: Double,
    val timestamp: LocalDateTime = LocalDateTime.now()
)

data class MarketStatus(
    val isOpen: Boolean,
    val message: String
)

interface MarketDataService {
    fun getMarketIndices(): Flow<List<MarketIndex>>
    fun getMarketStatus(): Flow<MarketStatus>
    suspend fun refreshMarketData()
}

class MarketDataServiceImpl : MarketDataService {
    
    private val _marketIndices = MutableStateFlow<List<MarketIndex>>(emptyList())
    private val _marketStatus = MutableStateFlow(MarketStatus(false, ""))
    
    private var updateJob: Job? = null
    
    init {
        startMarketDataUpdates()
    }
    
    override fun getMarketIndices(): Flow<List<MarketIndex>> = _marketIndices.asStateFlow()
    
    override fun getMarketStatus(): Flow<MarketStatus> = _marketStatus.asStateFlow()
    
    override suspend fun refreshMarketData() {
        updateMarketData()
    }
    
    private fun startMarketDataUpdates() {
        updateJob?.cancel()
        updateJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                updateMarketData()
                delay(30000) // 30초마다 업데이트
            }
        }
    }
    
    private fun updateMarketData() {
        val now = LocalDateTime.now()
        val currentTime = now.toLocalTime()
        
        // 한국 시장 시간 체크 (평일 9:00 - 15:30)
        val isMarketOpen = when (now.dayOfWeek.value) {
            in 1..5 -> currentTime.isAfter(LocalTime.of(9, 0)) && 
                      currentTime.isBefore(LocalTime.of(15, 30))
            else -> false
        }
        
        _marketStatus.value = if (isMarketOpen) {
            MarketStatus(true, "시장 개장 중")
        } else {
            when {
                currentTime.isBefore(LocalTime.of(9, 0)) -> MarketStatus(false, "장 시작 전")
                currentTime.isAfter(LocalTime.of(15, 30)) -> MarketStatus(false, "장 마감")
                else -> MarketStatus(false, "주말 휴장")
            }
        }
        
        // 기본값 설정 (실제 서비스에서는 API 호출 필요)
        if (_marketIndices.value.isEmpty()) {
            _marketIndices.value = listOf(
                MarketIndex("KOSPI", "코스피", 2450.0, 0.0, 0.0),
                MarketIndex("KOSDAQ", "코스닥", 740.0, 0.0, 0.0),
                MarketIndex("USD/KRW", "달러/원", 1342.0, 0.0, 0.0),
                MarketIndex("BTC/USD", "비트코인", 43500.0, 0.0, 0.0)
            )
        }
    }
    
    
    fun stopUpdates() {
        updateJob?.cancel()
    }
}

// 실제 API와 연동하는 구현체
class RealMarketDataService : MarketDataService {
    
    private val _marketIndices = MutableStateFlow<List<MarketIndex>>(emptyList())
    private val _marketStatus = MutableStateFlow(MarketStatus(false, ""))
    
    // 실제 API 클라이언트 (예: Retrofit, Ktor 등)
    // private val apiClient = MarketApiClient()
    
    override fun getMarketIndices(): Flow<List<MarketIndex>> = _marketIndices.asStateFlow()
    
    override fun getMarketStatus(): Flow<MarketStatus> = _marketStatus.asStateFlow()
    
    override suspend fun refreshMarketData() {
        try {
            // 실제 API 호출 예시
            // val kospiData = apiClient.getKospiIndex()
            // val kosdaqData = apiClient.getKosdaqIndex()
            // val exchangeRate = apiClient.getUsdKrwRate()
            // val bitcoinPrice = apiClient.getBitcoinPrice()
            
            // _marketIndices.value = listOf(
            //     MarketIndex(
            //         symbol = "KOSPI",
            //         name = "코스피",
            //         value = kospiData.currentValue,
            //         change = kospiData.change,
            //         changePercent = kospiData.changePercent
            //     ),
            //     // ... 다른 지수들
            // )
            
            // 기본값 사용 (실제 서비스에서는 API 호출 필요)
            _marketIndices.value = listOf(
                MarketIndex("KOSPI", "코스피", 2451.23, 29.45, 1.2),
                MarketIndex("KOSDAQ", "코스닥", 742.15, -5.93, -0.8),
                MarketIndex("USD/KRW", "달러/원", 1342.50, 4.03, 0.3),
                MarketIndex("BTC/USD", "비트코인", 43521.0, 913.94, 2.1)
            )
            updateMarketStatus()
            
        } catch (e: Exception) {
            // 에러 처리
            e.printStackTrace()
        }
    }
    
    
    private fun updateMarketStatus() {
        val now = LocalDateTime.now()
        val currentTime = now.toLocalTime()
        
        val isMarketOpen = when (now.dayOfWeek.value) {
            in 1..5 -> currentTime.isAfter(LocalTime.of(9, 0)) && 
                      currentTime.isBefore(LocalTime.of(15, 30))
            else -> false
        }
        
        _marketStatus.value = if (isMarketOpen) {
            MarketStatus(true, "시장 개장 중")
        } else {
            when {
                currentTime.isBefore(LocalTime.of(9, 0)) -> MarketStatus(false, "장 시작 전")
                currentTime.isAfter(LocalTime.of(15, 30)) -> MarketStatus(false, "장 마감")
                else -> MarketStatus(false, "주말 휴장")
            }
        }
    }
}

// WebSocket을 사용한 실시간 데이터 서비스
class WebSocketMarketDataService : MarketDataService {
    
    private val _marketIndices = MutableStateFlow<List<MarketIndex>>(emptyList())
    private val _marketStatus = MutableStateFlow(MarketStatus(false, ""))
    
    // WebSocket 클라이언트
    // private val webSocketClient = MarketWebSocketClient()
    
    init {
        connectToWebSocket()
    }
    
    override fun getMarketIndices(): Flow<List<MarketIndex>> = _marketIndices.asStateFlow()
    
    override fun getMarketStatus(): Flow<MarketStatus> = _marketStatus.asStateFlow()
    
    override suspend fun refreshMarketData() {
        // WebSocket은 자동으로 업데이트되므로 수동 새로고침은 재연결
        reconnectWebSocket()
    }
    
    private fun connectToWebSocket() {
        // WebSocket 연결 로직
        // webSocketClient.connect { data ->
        //     _marketIndices.value = parseMarketData(data)
        // }
        
        // WebSocket 연결 대기
        simulateWebSocketData()
    }
    
    private fun reconnectWebSocket() {
        // webSocketClient.disconnect()
        // webSocketClient.connect { data ->
        //     _marketIndices.value = parseMarketData(data)
        // }
    }
    
    private fun simulateWebSocketData() {
        // WebSocket 연결이 없을 때 기본값 설정
        _marketIndices.value = listOf(
            MarketIndex("KOSPI", "코스피", 2450.0, 0.0, 0.0),
            MarketIndex("KOSDAQ", "코스닥", 740.0, 0.0, 0.0),
            MarketIndex("USD/KRW", "달러/원", 1342.0, 0.0, 0.0),
            MarketIndex("BTC/USD", "비트코인", 43500.0, 0.0, 0.0)
        )
        updateMarketStatus()
    }
    
    private fun updateMarketStatus() {
        val now = LocalDateTime.now()
        val currentTime = now.toLocalTime()
        
        val isMarketOpen = when (now.dayOfWeek.value) {
            in 1..5 -> currentTime.isAfter(LocalTime.of(9, 0)) && 
                      currentTime.isBefore(LocalTime.of(15, 30))
            else -> false
        }
        
        _marketStatus.value = if (isMarketOpen) {
            MarketStatus(true, "시장 개장 중")
        } else {
            when {
                currentTime.isBefore(LocalTime.of(9, 0)) -> MarketStatus(false, "장 시작 전")
                currentTime.isAfter(LocalTime.of(15, 30)) -> MarketStatus(false, "장 마감")
                else -> MarketStatus(false, "주말 휴장")
            }
        }
    }
}