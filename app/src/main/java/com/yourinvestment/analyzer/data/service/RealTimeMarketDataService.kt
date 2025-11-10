package com.yourinvestment.analyzer.data.service

import com.yourinvestment.analyzer.data.api.FinanceApiService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class RealTimeMarketDataService : MarketDataService {
    
    private val _marketIndices = MutableStateFlow<List<MarketIndex>>(getDefaultIndices())
    private val _marketStatus = MutableStateFlow(MarketStatus(false, "초기화 중..."))
    
    private var updateJob: Job? = null
    
    // OkHttp 클라이언트 for direct API calls
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    
    // Retrofit for structured API calls
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.coingecko.com/api/v3/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(httpClient)
        .build()
    
    private val coinGeckoApi = retrofit.create(FinanceApiService::class.java)
    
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
                try {
                    updateMarketData()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(60000) // 1분마다 업데이트 (API 제한 고려)
            }
        }
    }
    
    private suspend fun updateMarketData() = withContext(Dispatchers.IO) {
        updateMarketStatus()
        
        val indices = mutableListOf<MarketIndex>()
        
        // 1. 비트코인 가격 (CoinGecko - 무료)
        try {
            val cryptoPrices = coinGeckoApi.getCryptoPrice(
                ids = "bitcoin",
                vsCurrencies = "usd",
                includeChange = true
            )
            
            cryptoPrices["bitcoin"]?.let { btcData ->
                indices.add(
                    MarketIndex(
                        symbol = "BTC/USD",
                        name = "비트코인",
                        value = btcData.usd,
                        change = btcData.usd * (btcData.usd24hChange ?: 0.0) / 100,
                        changePercent = btcData.usd24hChange ?: 0.0
                    )
                )
            }
        } catch (e: Exception) {
            // 실패시 이전 값 유지
            _marketIndices.value.find { it.symbol == "BTC/USD" }?.let { indices.add(it) }
        }
        
        // 2. 환율 정보 (Exchange Rate API - 무료)
        try {
            val exchangeRateUrl = "https://api.exchangerate-api.com/v4/latest/USD"
            val request = Request.Builder().url(exchangeRateUrl).build()
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                response.body?.string()?.let { jsonString ->
                    val json = JSONObject(jsonString)
                    val rates = json.getJSONObject("rates")
                    val krwRate = rates.getDouble("KRW")
                    
                    // 이전 값과 비교하여 변동률 계산
                    val previousRate = _marketIndices.value
                        .find { it.symbol == "USD/KRW" }?.value ?: krwRate
                    val change = krwRate - previousRate
                    val changePercent = if (previousRate != 0.0) (change / previousRate) * 100 else 0.0
                    
                    indices.add(
                        MarketIndex(
                            symbol = "USD/KRW",
                            name = "달러/원",
                            value = krwRate,
                            change = change,
                            changePercent = changePercent
                        )
                    )
                }
            }
        } catch (e: Exception) {
            _marketIndices.value.find { it.symbol == "USD/KRW" }?.let { indices.add(it) }
        }
        
        // 3. 한국 주식 지수
        // 한국 시장 데이터는 실제 서비스에서는 한국투자증권, 키움증권 등의 API 사용 필요
        // 현재는 이전 값 유지 또는 기본값 사용
        val kospiPrevious = _marketIndices.value.find { it.symbol == "KOSPI" }
        val kosdaqPrevious = _marketIndices.value.find { it.symbol == "KOSDAQ" }
        
        if (kospiPrevious != null) {
            indices.add(kospiPrevious)
        } else {
            indices.add(MarketIndex(
                symbol = "KOSPI",
                name = "코스피",
                value = 2450.0,
                change = 0.0,
                changePercent = 0.0
            ))
        }
        
        if (kosdaqPrevious != null) {
            indices.add(kosdaqPrevious)
        } else {
            indices.add(MarketIndex(
                symbol = "KOSDAQ",
                name = "코스닥",
                value = 740.0,
                change = 0.0,
                changePercent = 0.0
            ))
        }
        
        // 4. 추가 암호화폐 데이터
        try {
            val cryptoPrices = coinGeckoApi.getCryptoPrice(
                ids = "ethereum,ripple",
                vsCurrencies = "usd",
                includeChange = true
            )
            
            cryptoPrices["ethereum"]?.let { ethData ->
                indices.add(
                    MarketIndex(
                        symbol = "ETH/USD",
                        name = "이더리움",
                        value = ethData.usd,
                        change = ethData.usd * (ethData.usd24hChange ?: 0.0) / 100,
                        changePercent = ethData.usd24hChange ?: 0.0
                    )
                )
            }
        } catch (e: Exception) {
            // 실패시 무시
        }
        
        if (indices.isNotEmpty()) {
            _marketIndices.value = indices.sortedBy { 
                when(it.symbol) {
                    "KOSPI" -> 0
                    "KOSDAQ" -> 1
                    "USD/KRW" -> 2
                    "BTC/USD" -> 3
                    else -> 4
                }
            }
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
                now.dayOfWeek.value in 6..7 -> MarketStatus(false, "주말 휴장")
                currentTime.isBefore(LocalTime.of(9, 0)) -> MarketStatus(false, "장 시작 전")
                currentTime.isAfter(LocalTime.of(15, 30)) -> MarketStatus(false, "장 마감")
                else -> MarketStatus(false, "휴장")
            }
        }
    }
    
    private fun getDefaultIndices(): List<MarketIndex> {
        return listOf(
            MarketIndex("KOSPI", "코스피", 2450.0, 0.0, 0.0),
            MarketIndex("KOSDAQ", "코스닥", 740.0, 0.0, 0.0),
            MarketIndex("USD/KRW", "달러/원", 1340.0, 0.0, 0.0),
            MarketIndex("BTC/USD", "비트코인", 43000.0, 0.0, 0.0)
        )
    }
    
    fun stopUpdates() {
        updateJob?.cancel()
    }
}