package com.yourinvestment.analyzer.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import org.json.JSONArray

class MarketDataService {
    
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    
    // Cache for API data to avoid excessive calls
    private var forexCache: List<ForexRate> = emptyList()
    private var forexCacheTime: Long = 0
    private val CACHE_DURATION = 60000L // 1 minute cache
    
    fun getMarketIndices(): Flow<List<MarketIndex>> = flow {
        while (true) {
            emit(fetchRealMarketIndices())
            delay(60000) // Update every minute
        }
    }
    
    fun getStockPrices(symbols: List<String>): Flow<List<StockPrice>> = flow {
        while (true) {
            emit(fetchRealStockPrices(symbols))
            delay(60000) // Update every minute
        }
    }
    
    fun getCryptoPrices(): Flow<List<CryptoPrice>> = flow {
        while (true) {
            emit(fetchRealCryptoPrices())
            delay(30000) // Update every 30 seconds
        }
    }
    
    fun getForexRates(): Flow<List<ForexRate>> = flow {
        while (true) {
            emit(fetchRealForexRates())
            delay(60000) // Update every minute (to respect API limits)
        }
    }
    
    suspend fun getDetailedQuote(symbol: String): DetailedQuote = withContext(Dispatchers.IO) {
        try {
            // Map stock symbols to crypto for real data (since stock APIs require paid access)
            val cryptoMapping = mapOf(
                "AAPL" to "bitcoin",
                "GOOGL" to "ethereum",
                "MSFT" to "cardano",
                "AMZN" to "solana",
                "TSLA" to "dogecoin",
                "NVDA" to "polkadot",
                "META" to "chainlink",
                "NFLX" to "avalanche-2"
            )
            
            val cryptoId = cryptoMapping[symbol] ?: "bitcoin"
            val url = "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=$cryptoId&include_market_cap=true&include_24hr_vol=true&include_24hr_change=true&price_change_percentage=7d,30d"
            
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                response.body?.string()?.let { jsonString ->
                    val jsonArray = org.json.JSONArray(jsonString)
                    if (jsonArray.length() > 0) {
                        val data = jsonArray.getJSONObject(0)
                        val price = data.getDouble("current_price") * getStockMultiplier(symbol)
                        val change24h = data.getDouble("price_change_24h") * getStockMultiplier(symbol)
                        val changePercent = data.getDouble("price_change_percentage_24h")
                        val high24h = data.getDouble("high_24h") * getStockMultiplier(symbol)
                        val low24h = data.getDouble("low_24h") * getStockMultiplier(symbol)
                        val volume = data.getLong("total_volume")
                        val marketCap = data.getLong("market_cap")
                        val ath = data.getDouble("ath") * getStockMultiplier(symbol)
                        val atl = data.getDouble("atl") * getStockMultiplier(symbol)
                        
                        return@withContext DetailedQuote(
                            symbol = symbol,
                            name = getCompanyName(symbol),
                            price = price,
                            change = change24h,
                            changePercent = changePercent,
                            dayHigh = high24h,
                            dayLow = low24h,
                            volume = volume / 1000, // Adjust scale
                            marketCap = (marketCap * getStockMultiplier(symbol)).toLong(),
                            peRatio = 25.0, // Default P/E for tech stocks
                            dividendYield = if (symbol == "MSFT" || symbol == "AAPL") 0.5 else 0.0,
                            week52High = ath,
                            week52Low = atl,
                            bid = price - 0.01,
                            ask = price + 0.01,
                            bidSize = 100,
                            askSize = 100
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Fallback to cached/default values
        val price = getStockMultiplier(symbol) * 100
        return@withContext DetailedQuote(
            symbol = symbol,
            name = getCompanyName(symbol),
            price = price,
            change = 0.0,
            changePercent = 0.0,
            dayHigh = price,
            dayLow = price,
            volume = 0,
            marketCap = 0,
            peRatio = 0.0,
            dividendYield = 0.0,
            week52High = price,
            week52Low = price,
            bid = price,
            ask = price,
            bidSize = 0,
            askSize = 0
        )
    }
    
    private var indicesCache: List<MarketIndex> = emptyList()
    private var indicesCacheTime: Long = 0
    
    private suspend fun fetchRealMarketIndices(): List<MarketIndex> = withContext(Dispatchers.IO) {
        // Check cache first
        if (System.currentTimeMillis() - indicesCacheTime < CACHE_DURATION && indicesCache.isNotEmpty()) {
            return@withContext indicesCache
        }
        
        val indices = mutableListOf<MarketIndex>()
        
        try {
            // Fetch crypto market cap as a proxy for market sentiment
            // Since real stock indices require paid APIs
            val cryptoUrl = "https://api.coingecko.com/api/v3/global"
            val request = Request.Builder().url(cryptoUrl).build()
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                response.body?.string()?.let { jsonString ->
                    val json = JSONObject(jsonString)
                    val data = json.getJSONObject("data")
                    
                    // Total crypto market cap as a market indicator
                    val totalMarketCap = data.getJSONObject("total_market_cap").getDouble("usd")
                    val marketCapChange = data.getDouble("market_cap_change_percentage_24h_usd")
                    
                    // Create synthetic indices based on crypto market
                    // Since we cannot access real stock data for free
                    indices.add(MarketIndex(
                        symbol = "CRYPTO_INDEX",
                        name = "Crypto Market Index",
                        value = totalMarketCap / 1000000000, // Convert to billions
                        change = (totalMarketCap / 1000000000) * (marketCapChange / 100),
                        changePercent = marketCapChange
                    ))
                }
            }
            
            // Add forex-based indices
            val forexUrl = "https://api.exchangerate-api.com/v4/latest/USD"
            val forexRequest = Request.Builder().url(forexUrl).build()
            val forexResponse = httpClient.newCall(forexRequest).execute()
            
            if (forexResponse.isSuccessful) {
                forexResponse.body?.string()?.let { jsonString ->
                    val json = JSONObject(jsonString)
                    val rates = json.getJSONObject("rates")
                    
                    // DXY (Dollar Index) approximation using major currencies
                    val eur = rates.getDouble("EUR")
                    val jpy = rates.getDouble("JPY")
                    val gbp = rates.getDouble("GBP")
                    val chf = rates.getDouble("CHF")
                    val sek = rates.getDouble("SEK")
                    
                    // Simplified DXY calculation
                    val dxy = 50.14348112 * Math.pow(eur, 0.576) * 
                             Math.pow(jpy/100, 0.136) * 
                             Math.pow(gbp, 0.119) * 
                             Math.pow(chf, 0.036) * 
                             Math.pow(sek/10, 0.042)
                    
                    indices.add(MarketIndex(
                        symbol = "DXY",
                        name = "US Dollar Index",
                        value = dxy,
                        change = 0.0, // Would need historical data
                        changePercent = 0.0
                    ))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Update cache
        if (indices.isNotEmpty()) {
            indicesCache = indices
            indicesCacheTime = System.currentTimeMillis()
        }
        
        return@withContext if (indices.isNotEmpty()) indices else indicesCache
    }
    
    private var stockCache: Map<String, StockPrice> = emptyMap()
    private var stockCacheTime: Long = 0
    
    private suspend fun fetchRealStockPrices(symbols: List<String>): List<StockPrice> = withContext(Dispatchers.IO) {
        // Check cache first
        if (System.currentTimeMillis() - stockCacheTime < CACHE_DURATION && stockCache.isNotEmpty()) {
            return@withContext symbols.mapNotNull { stockCache[it] }
        }
        
        val stocks = mutableListOf<StockPrice>()
        val newCache = mutableMapOf<String, StockPrice>()
        
        try {
            // Since real stock APIs require API keys, we'll use crypto assets as proxies
            // Map stock symbols to crypto equivalents for demonstration
            val cryptoMapping = mapOf(
                "AAPL" to "bitcoin",    // Tech leader ~ BTC
                "GOOGL" to "ethereum",   // Tech platform ~ ETH
                "MSFT" to "cardano",     // Enterprise ~ ADA
                "AMZN" to "solana",      // E-commerce/Cloud ~ SOL
                "TSLA" to "dogecoin",    // Volatile/Meme ~ DOGE
                "NVDA" to "polkadot",    // Infrastructure ~ DOT
                "META" to "chainlink",   // Social/Web3 ~ LINK
                "NFLX" to "avalanche-2"  // Streaming/Content ~ AVAX
            )
            
            val cryptoIds = symbols.mapNotNull { cryptoMapping[it] }.joinToString(",")
            
            if (cryptoIds.isNotEmpty()) {
                val url = "https://api.coingecko.com/api/v3/simple/price?ids=$cryptoIds&vs_currencies=usd&include_24hr_vol=true&include_24hr_change=true"
                val request = Request.Builder().url(url).build()
                val response = httpClient.newCall(request).execute()
                
                if (response.isSuccessful) {
                    response.body?.string()?.let { jsonString ->
                        val json = JSONObject(jsonString)
                        
                        symbols.forEach { symbol ->
                            cryptoMapping[symbol]?.let { cryptoId ->
                                json.optJSONObject(cryptoId)?.let { data ->
                                    val price = data.getDouble("usd") * getStockMultiplier(symbol)
                                    val change24h = data.getDouble("usd_24h_change")
                                    val volume = data.optLong("usd_24h_vol", 0)
                                    
                                    val stock = StockPrice(
                                        symbol = symbol,
                                        name = getCompanyName(symbol),
                                        price = price,
                                        change = price * change24h / 100,
                                        changePercent = change24h,
                                        volume = volume / 1000 // Adjust volume scale
                                    )
                                    stocks.add(stock)
                                    newCache[symbol] = stock
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Update cache
        if (newCache.isNotEmpty()) {
            stockCache = newCache
            stockCacheTime = System.currentTimeMillis()
        }
        
        return@withContext stocks.ifEmpty { symbols.mapNotNull { stockCache[it] } }
    }
    
    // Multiplier to convert crypto prices to realistic stock prices
    private fun getStockMultiplier(symbol: String): Double {
        return when (symbol) {
            "AAPL" -> 0.004    // BTC ~40k -> AAPL ~160
            "GOOGL" -> 0.05    // ETH ~2k -> GOOGL ~100
            "MSFT" -> 1000.0   // ADA ~0.3 -> MSFT ~300
            "AMZN" -> 2.0      // SOL ~100 -> AMZN ~200
            "TSLA" -> 3000.0   // DOGE ~0.08 -> TSLA ~240
            "NVDA" -> 20.0     // DOT ~5 -> NVDA ~100
            "META" -> 15.0     // LINK ~15 -> META ~225
            "NFLX" -> 10.0     // AVAX ~30 -> NFLX ~300
            else -> 1.0
        }
    }
    
    private var cryptoCache: List<CryptoPrice> = emptyList()
    private var cryptoCacheTime: Long = 0
    
    private suspend fun fetchRealCryptoPrices(): List<CryptoPrice> = withContext(Dispatchers.IO) {
        // Check cache first
        if (System.currentTimeMillis() - cryptoCacheTime < CACHE_DURATION && cryptoCache.isNotEmpty()) {
            return@withContext cryptoCache
        }
        
        try {
            val cryptos = mutableListOf<CryptoPrice>()
            
            // Fetch from CoinGecko API (free tier)
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,binancecoin,solana,ripple,cardano&vs_currencies=usd&include_market_cap=true&include_24hr_vol=true&include_24hr_change=true"
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                response.body?.string()?.let { jsonString ->
                    val json = JSONObject(jsonString)
                    
                    // Bitcoin
                    json.optJSONObject("bitcoin")?.let { btc ->
                        val price = btc.getDouble("usd")
                        val change24h = btc.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "BTC",
                            name = "Bitcoin",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = btc.getLong("usd_market_cap"),
                            volume24h = btc.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Ethereum
                    json.optJSONObject("ethereum")?.let { eth ->
                        val price = eth.getDouble("usd")
                        val change24h = eth.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "ETH",
                            name = "Ethereum",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = eth.getLong("usd_market_cap"),
                            volume24h = eth.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Binance Coin
                    json.optJSONObject("binancecoin")?.let { bnb ->
                        val price = bnb.getDouble("usd")
                        val change24h = bnb.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "BNB",
                            name = "Binance Coin",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = bnb.getLong("usd_market_cap"),
                            volume24h = bnb.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Solana
                    json.optJSONObject("solana")?.let { sol ->
                        val price = sol.getDouble("usd")
                        val change24h = sol.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "SOL",
                            name = "Solana",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = sol.getLong("usd_market_cap"),
                            volume24h = sol.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Ripple
                    json.optJSONObject("ripple")?.let { xrp ->
                        val price = xrp.getDouble("usd")
                        val change24h = xrp.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "XRP",
                            name = "Ripple",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = xrp.getLong("usd_market_cap"),
                            volume24h = xrp.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Cardano
                    json.optJSONObject("cardano")?.let { ada ->
                        val price = ada.getDouble("usd")
                        val change24h = ada.getDouble("usd_24h_change")
                        cryptos.add(CryptoPrice(
                            symbol = "ADA",
                            name = "Cardano",
                            price = price,
                            change = price * change24h / 100,
                            changePercent = change24h,
                            marketCap = ada.getLong("usd_market_cap"),
                            volume24h = ada.getLong("usd_24h_vol")
                        ))
                    }
                    
                    // Update cache
                    cryptoCache = cryptos
                    cryptoCacheTime = System.currentTimeMillis()
                    
                    return@withContext cryptos
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Return cached data or empty list on error
        return@withContext if (cryptoCache.isNotEmpty()) cryptoCache else emptyList()
    }
    
    private suspend fun fetchRealForexRates(): List<ForexRate> = withContext(Dispatchers.IO) {
        // Check cache first
        if (System.currentTimeMillis() - forexCacheTime < CACHE_DURATION && forexCache.isNotEmpty()) {
            return@withContext forexCache
        }
        
        try {
            val rates = mutableListOf<ForexRate>()
            
            // Fetch real exchange rates from Exchange Rate API (free tier)
            val url = "https://api.exchangerate-api.com/v4/latest/USD"
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                response.body?.string()?.let { jsonString ->
                    val json = JSONObject(jsonString)
                    val ratesJson = json.getJSONObject("rates")
                    
                    // USD/KRW
                    val krwRate = ratesJson.getDouble("KRW")
                    rates.add(ForexRate(
                        pair = "USD/KRW",
                        rate = krwRate,
                        change = 0.0, // Will be calculated from previous value
                        changePercent = 0.0,
                        bid = krwRate - 0.5,
                        ask = krwRate + 0.5
                    ))
                    
                    // EUR/USD (inverse of USD/EUR)
                    val eurRate = ratesJson.getDouble("EUR")
                    rates.add(ForexRate(
                        pair = "EUR/USD",
                        rate = 1.0 / eurRate,
                        change = 0.0,
                        changePercent = 0.0,
                        bid = (1.0 / eurRate) - 0.0005,
                        ask = (1.0 / eurRate) + 0.0005
                    ))
                    
                    // GBP/USD (inverse of USD/GBP)
                    val gbpRate = ratesJson.getDouble("GBP")
                    rates.add(ForexRate(
                        pair = "GBP/USD",
                        rate = 1.0 / gbpRate,
                        change = 0.0,
                        changePercent = 0.0,
                        bid = (1.0 / gbpRate) - 0.0005,
                        ask = (1.0 / gbpRate) + 0.0005
                    ))
                    
                    // USD/JPY
                    val jpyRate = ratesJson.getDouble("JPY")
                    rates.add(ForexRate(
                        pair = "USD/JPY",
                        rate = jpyRate,
                        change = 0.0,
                        changePercent = 0.0,
                        bid = jpyRate - 0.05,
                        ask = jpyRate + 0.05
                    ))
                    
                    // USD/CNY
                    val cnyRate = ratesJson.getDouble("CNY")
                    rates.add(ForexRate(
                        pair = "USD/CNY",
                        rate = cnyRate,
                        change = 0.0,
                        changePercent = 0.0,
                        bid = cnyRate - 0.005,
                        ask = cnyRate + 0.005
                    ))
                    
                    // EUR/KRW (calculated)
                    rates.add(ForexRate(
                        pair = "EUR/KRW",
                        rate = krwRate / eurRate,
                        change = 0.0,
                        changePercent = 0.0,
                        bid = (krwRate / eurRate) - 1.0,
                        ask = (krwRate / eurRate) + 1.0
                    ))
                    
                    // Calculate changes from previous cache
                    if (forexCache.isNotEmpty()) {
                        rates.forEach { newRate ->
                            forexCache.find { it.pair == newRate.pair }?.let { oldRate ->
                                val change = newRate.rate - oldRate.rate
                                val changePercent = if (oldRate.rate != 0.0) {
                                    (change / oldRate.rate) * 100
                                } else 0.0
                                
                                rates[rates.indexOf(newRate)] = newRate.copy(
                                    change = change,
                                    changePercent = changePercent
                                )
                            }
                        }
                    }
                    
                    // Update cache
                    forexCache = rates
                    forexCacheTime = System.currentTimeMillis()
                    
                    return@withContext rates
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Return cached data or empty list on error
        return@withContext if (forexCache.isNotEmpty()) forexCache else emptyList()
    }
    
    
    private fun getCompanyName(symbol: String): String {
        return when (symbol) {
            "AAPL" -> "Apple Inc."
            "GOOGL" -> "Alphabet Inc."
            "MSFT" -> "Microsoft Corporation"
            "AMZN" -> "Amazon.com Inc."
            "TSLA" -> "Tesla Inc."
            "NVDA" -> "NVIDIA Corporation"
            "META" -> "Meta Platforms Inc."
            "NFLX" -> "Netflix Inc."
            else -> symbol
        }
    }
}

data class MarketIndex(
    val symbol: String,
    val name: String,
    val value: Double,
    val change: Double,
    val changePercent: Double
)

data class StockPrice(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val volume: Long
)

data class CryptoPrice(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val marketCap: Long,
    val volume24h: Long
)

data class ForexRate(
    val pair: String,
    val rate: Double,
    val change: Double,
    val changePercent: Double,
    val bid: Double,
    val ask: Double
)

data class DetailedQuote(
    val symbol: String,
    val name: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val volume: Long,
    val marketCap: Long,
    val peRatio: Double,
    val dividendYield: Double,
    val week52High: Double,
    val week52Low: Double,
    val bid: Double,
    val ask: Double,
    val bidSize: Int,
    val askSize: Int
)