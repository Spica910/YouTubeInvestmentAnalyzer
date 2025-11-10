package com.yourinvestment.analyzer.data.api

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Path
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

interface FinanceApiService {
    
    // Alpha Vantage API for stock data
    @GET("query")
    suspend fun getStockQuote(
        @Query("function") function: String = "GLOBAL_QUOTE",
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): AlphaVantageQuoteResponse
    
    // Exchange rate API
    @GET("query")
    suspend fun getExchangeRate(
        @Query("function") function: String = "CURRENCY_EXCHANGE_RATE",
        @Query("from_currency") fromCurrency: String,
        @Query("to_currency") toCurrency: String,
        @Query("apikey") apiKey: String
    ): AlphaVantageExchangeResponse
    
    // CoinGecko API for crypto prices (no API key required)
    @GET("https://api.coingecko.com/api/v3/simple/price")
    suspend fun getCryptoPrice(
        @Query("ids") ids: String,
        @Query("vs_currencies") vsCurrencies: String = "usd",
        @Query("include_24hr_change") includeChange: Boolean = true
    ): Map<String, CryptoPriceData>
    
    // Korea Investment API (한국투자증권 API)
    @GET("uapi/domestic-stock/v1/quotations/inquire-price")
    suspend fun getKospiKosdaq(
        @Query("fid_cond_mrkt_div_code") marketCode: String, // J: KOSPI, Q: KOSDAQ
        @Query("fid_input_iscd") stockCode: String
    ): KoreaStockResponse
}

@Serializable
data class AlphaVantageQuoteResponse(
    @SerialName("Global Quote")
    val globalQuote: GlobalQuote? = null,
    @SerialName("Error Message")
    val errorMessage: String? = null
)

@Serializable
data class GlobalQuote(
    @SerialName("01. symbol")
    val symbol: String,
    @SerialName("05. price")
    val price: String,
    @SerialName("09. change")
    val change: String,
    @SerialName("10. change percent")
    val changePercent: String
)

@Serializable
data class AlphaVantageExchangeResponse(
    @SerialName("Realtime Currency Exchange Rate")
    val exchangeRate: ExchangeRateData? = null
)

@Serializable
data class ExchangeRateData(
    @SerialName("1. From_Currency Code")
    val fromCurrency: String,
    @SerialName("3. To_Currency Code")
    val toCurrency: String,
    @SerialName("5. Exchange Rate")
    val exchangeRate: String,
    @SerialName("9. Ask Price")
    val askPrice: String? = null
)

@Serializable
data class CryptoPriceData(
    val usd: Double,
    @SerialName("usd_24h_change")
    val usd24hChange: Double? = null
)

@Serializable
data class KoreaStockResponse(
    val output: KoreaStockData? = null,
    @SerialName("rt_cd")
    val responseCode: String? = null,
    val msg1: String? = null
)

@Serializable
data class KoreaStockData(
    @SerialName("stck_prpr")
    val currentPrice: String? = null, // 현재가
    @SerialName("prdy_vrss")
    val changeAmount: String? = null, // 전일대비
    @SerialName("prdy_ctrt")
    val changeRate: String? = null, // 전일대비율
    @SerialName("stck_hgpr")
    val highPrice: String? = null, // 최고가
    @SerialName("stck_lwpr")
    val lowPrice: String? = null // 최저가
)

// 무료 API들을 조합한 실제 마켓 데이터 제공자
class FreeMarketDataProvider {
    companion object {
        // Alpha Vantage 무료 API 키 (월 500 요청)
        const val ALPHA_VANTAGE_API_KEY = "demo" // 실제 사용시 변경 필요
        
        // 한국 주식 대용 데이터 - Yahoo Finance API
        const val KOSPI_YAHOO_SYMBOL = "^KS11"
        const val KOSDAQ_YAHOO_SYMBOL = "^KQ11"
        
        // Exchange Rate API (무료)
        const val EXCHANGE_RATE_API_URL = "https://api.exchangerate-api.com/v4/latest/USD"
    }
}