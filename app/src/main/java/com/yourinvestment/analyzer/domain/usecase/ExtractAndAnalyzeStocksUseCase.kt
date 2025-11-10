package com.yourinvestment.analyzer.domain.usecase

import com.yourinvestment.analyzer.analysis.engine.GeminiAnalysisEngine
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.plugin.base.AnalysisInput
import com.yourinvestment.analyzer.plugin.base.AnalysisType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ExtractAndAnalyzeStocksUseCase(
    private val geminiAnalysisEngine: GeminiAnalysisEngine,
    private val repository: AnalysisRepository
) {
    suspend operator fun invoke(
        videoTitle: String,
        videoDescription: String?,
        videoTranscript: String? = null
    ): DetailedStockAnalysisResult = withContext(Dispatchers.IO) {
        
        val contentText = buildString {
            append("제목: $videoTitle\n")
            videoDescription?.let { append("설명: $it\n") }
            videoTranscript?.let { append("대본: $it\n") }
        }
        
        // 1. 종목 추출 및 분석
        val stockAnalysis = extractAndAnalyzeStocks(contentText)
        
        // 2. 각 종목에 대한 투자 신호 생성
        val investmentSignals = generateInvestmentSignals(stockAnalysis)
        
        // 3. 투자 신호 저장
        investmentSignals.forEach { signal ->
            repository.saveInvestmentSignal(signal)
        }
        
        DetailedStockAnalysisResult(
            mentionedStocks = stockAnalysis,
            investmentSignals = investmentSignals,
            overallRecommendation = generateOverallRecommendation(stockAnalysis)
        )
    }
    
    private suspend fun extractAndAnalyzeStocks(content: String): List<StockMention> {
        val prompt = """
            다음 유튜브 콘텐츠에서 언급된 모든 주식/종목을 추출하고 각각에 대해 상세 분석해주세요.
            
            콘텐츠:
            $content
            
            JSON 배열 형식으로 응답해주세요. 각 종목에 대해 다음 정보를 포함하세요:
            [
                {
                    "symbol": "종목 코드 (예: AAPL, 005930)",
                    "name": "종목명 (예: Apple, 삼성전자)",
                    "market": "시장 (예: NASDAQ, KOSPI, KOSDAQ)",
                    "context": "영상에서 언급된 맥락",
                    "sentiment": "긍정/중립/부정",
                    "recommendation": "매수/보유/매도/관망",
                    "targetPrice": "목표가 (숫자만, 없으면 null)",
                    "stopLoss": "손절가 (숫자만, 없으면 null)",
                    "timeHorizon": "SHORT/MEDIUM/LONG",
                    "reasoning": "추천 이유 또는 분석 내용",
                    "risks": "주요 리스크 요인들",
                    "opportunities": "주요 기회 요인들",
                    "technicalIndicators": "기술적 지표 언급 사항",
                    "fundamentals": "펀더멘털 언급 사항",
                    "confidence": 0.0-1.0 사이의 신뢰도
                }
            ]
            
            종목이 언급되지 않았다면 빈 배열 []을 반환하세요.
        """.trimIndent()
        
        val analysisResult = geminiAnalysisEngine.analyze(
            AnalysisInput(
                text = prompt,
                type = AnalysisType.INVESTMENT_INSIGHTS,
                contentId = "stock_extraction"
            )
        )
        
        return try {
            val jsonArray = JSONArray(analysisResult.result)
            val stocks = mutableListOf<StockMention>()
            
            for (i in 0 until jsonArray.length()) {
                val stockJson = jsonArray.getJSONObject(i)
                stocks.add(
                    StockMention(
                        symbol = stockJson.optString("symbol", "UNKNOWN"),
                        name = stockJson.optString("name", "Unknown Stock"),
                        market = stockJson.optString("market", "UNKNOWN"),
                        context = stockJson.optString("context", ""),
                        sentiment = stockJson.optString("sentiment", "중립"),
                        recommendation = parseRecommendation(stockJson.optString("recommendation", "HOLD")),
                        targetPrice = stockJson.optDouble("targetPrice", Double.NaN).let { 
                            if (it.isNaN()) null else it 
                        },
                        stopLoss = stockJson.optDouble("stopLoss", Double.NaN).let { 
                            if (it.isNaN()) null else it 
                        },
                        timeHorizon = parseTimeHorizon(stockJson.optString("timeHorizon", "MEDIUM")),
                        reasoning = stockJson.optString("reasoning", ""),
                        risks = stockJson.optString("risks", ""),
                        opportunities = stockJson.optString("opportunities", ""),
                        technicalIndicators = stockJson.optString("technicalIndicators", ""),
                        fundamentals = stockJson.optString("fundamentals", ""),
                        confidence = stockJson.optDouble("confidence", 0.5)
                    )
                )
            }
            
            stocks
        } catch (e: Exception) {
            // JSON 파싱 실패 시 기본 분석 시도
            extractStocksBasic(content)
        }
    }
    
    private suspend fun extractStocksBasic(content: String): List<StockMention> {
        // 간단한 패턴 매칭으로 종목 추출
        val koreanStockPattern = """(삼성전자|SK하이닉스|NAVER|네이버|카카오|LG화학|현대차|현대자동차|SK이노베이션|포스코|셀트리온|삼성바이오|삼성SDI|기아|LG에너지솔루션)""".toRegex(RegexOption.IGNORE_CASE)
        val usStockPattern = """(AAPL|Apple|MSFT|Microsoft|GOOGL|Google|AMZN|Amazon|TSLA|Tesla|META|Facebook|NVDA|Nvidia|JPM|V|Visa|MA|Mastercard|NFLX|Netflix)""".toRegex(RegexOption.IGNORE_CASE)
        
        val stocks = mutableListOf<StockMention>()
        
        koreanStockPattern.findAll(content).forEach { match ->
            val stockName = match.value
            stocks.add(
                StockMention(
                    symbol = getKoreanStockCode(stockName),
                    name = stockName,
                    market = "KOSPI",
                    context = extractContext(content, match.range.first),
                    sentiment = "중립",
                    recommendation = "HOLD",
                    timeHorizon = "MEDIUM",
                    reasoning = "영상에서 언급된 종목",
                    confidence = 0.3
                )
            )
        }
        
        usStockPattern.findAll(content).forEach { match ->
            val stockName = match.value
            stocks.add(
                StockMention(
                    symbol = getUSStockSymbol(stockName),
                    name = stockName,
                    market = "NASDAQ",
                    context = extractContext(content, match.range.first),
                    sentiment = "중립",
                    recommendation = "HOLD",
                    timeHorizon = "MEDIUM",
                    reasoning = "영상에서 언급된 종목",
                    confidence = 0.3
                )
            )
        }
        
        return stocks.distinctBy { it.symbol }
    }
    
    private fun extractContext(content: String, position: Int): String {
        val start = maxOf(0, position - 100)
        val end = minOf(content.length, position + 100)
        return content.substring(start, end)
    }
    
    private fun getKoreanStockCode(name: String): String {
        return when(name.uppercase()) {
            "삼성전자" -> "005930"
            "SK하이닉스" -> "000660"
            "NAVER", "네이버" -> "035420"
            "카카오" -> "035720"
            "LG화학" -> "051910"
            "현대차", "현대자동차" -> "005380"
            "SK이노베이션" -> "096770"
            "포스코" -> "005490"
            "셀트리온" -> "068270"
            "삼성바이오" -> "207940"
            "삼성SDI" -> "006400"
            "기아" -> "000270"
            "LG에너지솔루션" -> "373220"
            else -> "UNKNOWN"
        }
    }
    
    private fun getUSStockSymbol(name: String): String {
        return when(name.uppercase()) {
            "APPLE" -> "AAPL"
            "MICROSOFT" -> "MSFT"
            "GOOGLE" -> "GOOGL"
            "AMAZON" -> "AMZN"
            "TESLA" -> "TSLA"
            "FACEBOOK", "META" -> "META"
            "NVIDIA" -> "NVDA"
            "NETFLIX" -> "NFLX"
            "VISA" -> "V"
            "MASTERCARD" -> "MA"
            else -> name.uppercase()
        }
    }
    
    private fun parseRecommendation(rec: String): String {
        return when(rec.uppercase()) {
            "매수", "BUY", "적극매수", "STRONG BUY" -> "BUY"
            "매도", "SELL", "적극매도", "STRONG SELL" -> "SELL"
            "보유", "홀드", "HOLD", "관망", "WAIT" -> "HOLD"
            else -> "HOLD"
        }
    }
    
    private fun parseTimeHorizon(horizon: String): String {
        return when(horizon.uppercase()) {
            "단기", "SHORT", "1개월", "1주" -> "SHORT"
            "중기", "MEDIUM", "3개월", "6개월" -> "MEDIUM"
            "장기", "LONG", "1년", "연말" -> "LONG"
            else -> "MEDIUM"
        }
    }
    
    private fun generateInvestmentSignals(stocks: List<StockMention>): List<InvestmentSignalEntity> {
        return stocks.mapNotNull { stock ->
            if (stock.confidence >= 0.4) {  // 신뢰도가 일정 수준 이상인 경우만
                InvestmentSignalEntity(
                    assetSymbol = stock.symbol,
                    assetType = if (stock.market in listOf("KOSPI", "KOSDAQ")) "주식(한국)" else "주식(미국)",
                    signalType = stock.recommendation,
                    confidence = stock.confidence,
                    reasoning = buildString {
                        append(stock.reasoning)
                        if (stock.technicalIndicators.isNotEmpty()) {
                            append("\n기술적 지표: ${stock.technicalIndicators}")
                        }
                        if (stock.fundamentals.isNotEmpty()) {
                            append("\n펀더멘털: ${stock.fundamentals}")
                        }
                    },
                    targetPrice = stock.targetPrice,
                    stopLoss = stock.stopLoss,
                    technicalScore = if (stock.technicalIndicators.isNotEmpty()) 0.7 else 0.5,
                    fundamentalScore = if (stock.fundamentals.isNotEmpty()) 0.7 else 0.5,
                    sentimentScore = when(stock.sentiment) {
                        "긍정" -> 0.8
                        "부정" -> 0.2
                        else -> 0.5
                    },
                    riskLevel = assessRiskLevel(stock),
                    timeHorizon = stock.timeHorizon
                )
            } else null
        }
    }
    
    private fun assessRiskLevel(stock: StockMention): String {
        val riskScore = when {
            stock.risks.contains("변동성", ignoreCase = true) -> 0.8
            stock.risks.contains("규제", ignoreCase = true) -> 0.7
            stock.risks.contains("경쟁", ignoreCase = true) -> 0.6
            else -> 0.5
        }
        
        return when {
            riskScore >= 0.7 -> "HIGH"
            riskScore >= 0.4 -> "MEDIUM"
            else -> "LOW"
        }
    }
    
    private fun generateOverallRecommendation(stocks: List<StockMention>): String {
        if (stocks.isEmpty()) {
            return "이 영상에서는 구체적인 종목 언급이 없습니다."
        }
        
        val buyCount = stocks.count { it.recommendation == "BUY" }
        val sellCount = stocks.count { it.recommendation == "SELL" }
        val avgConfidence = stocks.map { it.confidence }.average()
        
        return buildString {
            append("📊 종목 분석 결과\n\n")
            append("총 ${stocks.size}개 종목 분석\n")
            append("• 매수 추천: ${buyCount}개\n")
            append("• 매도 추천: ${sellCount}개\n")
            append("• 보유/관망: ${stocks.size - buyCount - sellCount}개\n")
            append("• 평균 신뢰도: ${(avgConfidence * 100).toInt()}%\n\n")
            
            if (avgConfidence < 0.5) {
                append("⚠️ 주의: 영상의 정보만으로는 명확한 투자 판단이 어렵습니다. 추가 조사를 권장합니다.\n")
            }
            
            stocks.filter { it.confidence >= 0.6 }.forEach { stock ->
                append("\n【${stock.name}(${stock.symbol})】\n")
                append("• 추천: ${stock.recommendation}\n")
                append("• 이유: ${stock.reasoning}\n")
                if (stock.targetPrice != null) {
                    append("• 목표가: ${stock.targetPrice}\n")
                }
                if (stock.risks.isNotEmpty()) {
                    append("• 리스크: ${stock.risks}\n")
                }
            }
        }
    }
}

data class StockMention(
    val symbol: String,
    val name: String,
    val market: String,
    val context: String = "",
    val sentiment: String = "중립",
    val recommendation: String = "HOLD",
    val targetPrice: Double? = null,
    val stopLoss: Double? = null,
    val timeHorizon: String = "MEDIUM",
    val reasoning: String = "",
    val risks: String = "",
    val opportunities: String = "",
    val technicalIndicators: String = "",
    val fundamentals: String = "",
    val confidence: Double = 0.5
)

data class DetailedStockAnalysisResult(
    val mentionedStocks: List<StockMention>,
    val investmentSignals: List<InvestmentSignalEntity>,
    val overallRecommendation: String
)