package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import com.yourinvestment.analyzer.domain.model.VideoAnalysis
import com.yourinvestment.analyzer.plugin.base.AnalysisInput
import com.yourinvestment.analyzer.plugin.base.AnalysisType
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File

/**
 * 통합 분석 파이프라인
 * 오디오 추출 → Gemini 전사/전처리 → Gemini 시장 분석
 */
class IntegratedAnalysisPipeline(
    private val context: Context,
    private val geminiApiKey: String
) {

    private val audioExtractor = AudioExtractionService(context)
    private val speechToText = SpeechToTextService(context, geminiApiKey)
    private val geminiEngine = GeminiAnalysisEngine(geminiApiKey)
    private val geminiMarketAnalyzer = GeminiMarketAnalyzer(geminiApiKey)

    // 분석 진행 상태를 위한 Flow
    private val _analysisProgress = MutableStateFlow(AnalysisProgress())
    val analysisProgress: StateFlow<AnalysisProgress> = _analysisProgress.asStateFlow()
    
    /**
     * YouTube 비디오 완전 분석
     * 자막이 없는 경우 오디오 추출 및 전사 수행
     */
    suspend fun analyzeYouTubeVideo(
        videoUrl: String,
        videoTitle: String? = null,
        existingSubtitles: String? = null
    ): Result<ComprehensiveAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            updateProgress("분석 시작", 0)
            
            // 1단계: 텍스트 콘텐츠 준비
            val textContent = if (existingSubtitles.isNullOrEmpty()) {
                updateProgress("오디오 추출 중...", 10)
                val audioContent = extractAndTranscribeAudio(videoUrl)
                audioContent.getOrThrow()
            } else {
                updateProgress("자막 사용", 10)
                existingSubtitles
            }
            
            // 2단계: Gemini로 콘텐츠 정제 및 핵심 정보 추출
            updateProgress("Gemini 분석 중...", 30)
            val geminiAnalysis = analyzeWithGemini(textContent, videoTitle)
            
            // 3단계: 주식 종목 및 키워드 추출
            updateProgress("종목 추출 중...", 50)
            val extractedInfo = extractStocksAndKeywords(geminiAnalysis)
            
            // 4단계: Gemini로 심층 시장 분석
            updateProgress("시장 분석 중...", 70)
            val marketAnalysis = if (extractedInfo.stocks.isNotEmpty()) {
                analyzeMarketWithGemini(
                    extractedInfo.stocks,
                    geminiAnalysis.investmentInsights,
                    textContent
                )
            } else {
                null
            }
            
            // 5단계: 결과 통합
            updateProgress("분석 완료", 100)
            Result.success(
                ComprehensiveAnalysisResult(
                    videoUrl = videoUrl,
                    videoTitle = videoTitle ?: "제목 없음",
                    transcription = textContent,
                    geminiAnalysis = geminiAnalysis,
                    extractedStocks = extractedInfo.stocks,
                    extractedKeywords = extractedInfo.keywords,
                    marketAnalysis = marketAnalysis,
                    timestamp = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            updateProgress("분석 실패: ${e.message}", -1)
            Result.failure(e)
        }
    }
    
    /**
     * 오디오 추출 및 전사
     */
    private suspend fun extractAndTranscribeAudio(videoUrl: String): Result<String> {
        return coroutineScope {
            try {
                // 임시 파일 경로 생성
                val tempDir = File(context.cacheDir, "audio_temp")
                tempDir.mkdirs()
                val audioFile = File(tempDir, "audio_${System.currentTimeMillis()}.mp4")
                
                // YouTube에서 오디오 추출
                val extractionResult = audioExtractor.extractAudioFromYouTube(
                    videoUrl,
                    audioFile.absolutePath
                )
                
                if (extractionResult.isFailure) {
                    return@coroutineScope Result.failure(
                        extractionResult.exceptionOrNull() ?: Exception("오디오 추출 실패")
                    )
                }
                
                // 오디오를 텍스트로 변환 (Android STT + Gemini 사용)
                val transcriptionResult = speechToText.transcribeWithGemini(
                    audioFile = audioFile
                )
                
                // 임시 파일 삭제
                audioFile.delete()
                
                if (transcriptionResult.isSuccess) {
                    Result.success(transcriptionResult.getOrNull()!!.fullText)
                } else {
                    Result.failure(transcriptionResult.exceptionOrNull()!!)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    
    /**
     * Gemini를 사용한 콘텐츠 분석 - 음성 내용 정리 포함
     */
    private suspend fun analyzeWithGemini(
        content: String,
        title: String?
    ): GeminiAnalysisResult = coroutineScope {
        val analysisJobs = listOf(
            async {
                // 전체 요약 및 음성 내용 정리
                geminiEngine.analyze(
                    AnalysisInput(
                        contentId = "video",
                        text = content,
                        type = AnalysisType.SUMMARY,
                        metadata = mapOf(
                            "title" to (title ?: ""),
                            "analysisMode" to "comprehensive_transcript"
                        )
                    )
                )
            },
            async {
                // 투자 인사이트 및 종목 언급 추출
                geminiEngine.analyze(
                    AnalysisInput(
                        contentId = "video",
                        text = content,
                        type = AnalysisType.INVESTMENT_INSIGHTS,
                        metadata = mapOf(
                            "title" to (title ?: ""),
                            "focusOn" to "stock_mentions"
                        )
                    )
                )
            },
            async {
                // 리스크 평가
                geminiEngine.analyze(
                    AnalysisInput(
                        contentId = "video",
                        text = content,
                        type = AnalysisType.RISK_ASSESSMENT,
                        metadata = mapOf("title" to (title ?: ""))
                    )
                )
            },
            async {
                // 감정 분석 추가
                geminiEngine.analyze(
                    AnalysisInput(
                        contentId = "video",
                        text = content,
                        type = AnalysisType.SENTIMENT,
                        metadata = mapOf("title" to (title ?: ""))
                    )
                )
            }
        )
        
        val results = analysisJobs.awaitAll()
        
        GeminiAnalysisResult(
            summary = results[0].result,
            investmentInsights = results[1].result,
            riskAssessment = results[2].result,
            confidence = results.map { it.confidence }.average(),
            sentimentAnalysis = results[3].result
        )
    }
    
    /**
     * 텍스트에서 주식 종목 및 키워드 추출
     */
    private suspend fun extractStocksAndKeywords(
        geminiAnalysis: GeminiAnalysisResult
    ): ExtractedInfo {
        val combinedText = "${geminiAnalysis.summary} ${geminiAnalysis.investmentInsights}"
        
        // 한국 주식 종목 패턴 (예: 삼성전자, SK하이닉스 등)
        val stockPattern = """([가-힣]+(?:전자|화학|건설|증권|은행|제약|바이오|엔터|게임즈|홀딩스|그룹|산업|중공업|조선|해운|항공|통신|에너지|파워|모빌리티|배터리|소프트|테크|시스템))""".toRegex()
        
        // 미국 주식 티커 패턴 (예: AAPL, GOOGL, TSLA)
        val tickerPattern = """([A-Z]{2,5})(?=\s|,|\\.|$)""".toRegex()
        
        val stocks = mutableSetOf<String>()
        val keywords = mutableSetOf<String>()
        
        // 한국 주식 추출
        stockPattern.findAll(combinedText).forEach { match ->
            stocks.add(match.value)
        }
        
        // 미국 주식 티커 추출
        tickerPattern.findAll(combinedText).forEach { match ->
            val ticker = match.value
            // 일반적인 미국 주식 티커인지 검증
            if (isValidTicker(ticker)) {
                stocks.add(ticker)
            }
        }
        
        // 투자 관련 키워드 추출
        val keywordPattern = """(AI|인공지능|반도체|전기차|배터리|2차전지|바이오|메타버스|NFT|블록체인|수소|신재생|5G|6G|자율주행|로봇|드론|우주|항공|국방|게임|엔터테인먼트|부동산|리츠|금리|인플레이션|경기침체|성장주|가치주|배당주)""".toRegex()
        
        keywordPattern.findAll(combinedText).forEach { match ->
            keywords.add(match.value)
        }
        
        return ExtractedInfo(
            stocks = stocks.toList(),
            keywords = keywords.toList()
        )
    }
    
    /**
     * Gemini를 사용한 심층 시장 분석 - 영상 컨텍스트 기반
     */
    private suspend fun analyzeMarketWithGemini(
        stocks: List<String>,
        investmentContext: String,
        fullContext: String
    ): MarketAnalysisResult? {
        return try {
            // 기본 종합 시장 분석
            val marketResult = geminiMarketAnalyzer.analyzeMarket(
                stockSymbols = stocks,
                context = buildString {
                    append("영상에서 언급된 투자 인사이트:\n")
                    append(investmentContext)
                    append("\n\n전체 컨텍스트:\n")
                    append(fullContext.take(2000)) // 길이 제한
                },
                analysisType = MarketAnalysisType.COMPREHENSIVE
            )

            // 트렌드 분석 추가 (영상 기반)
            val keywords = extractKeywordsFromContext(investmentContext)
            val trendResult = if (keywords.isNotEmpty()) {
                geminiMarketAnalyzer.analyzeRealtimeTrends(
                    keywords = keywords,
                    videoContext = fullContext.take(1000),
                    timeframe = "영상에서 언급된 최근 동향"
                )
            } else null

            // 섹터별 기회 분석
            val sectorResult = if (stocks.isNotEmpty()) {
                val sectors = identifySectorsFromStocks(stocks)
                if (sectors.isNotEmpty()) {
                    geminiMarketAnalyzer.analyzeSectorOpportunities(
                        sectors = sectors,
                        marketContext = investmentContext
                    )
                } else null
            } else null

            if (marketResult.isSuccess) {
                val baseAnalysis = marketResult.getOrNull()
                val trends = trendResult?.getOrNull()
                val sectorAnalysis = sectorResult?.getOrNull()

                // 결과 통합
                baseAnalysis?.copy(
                    news = buildString {
                        append(baseAnalysis.news)
                        trends?.let {
                            append("\n\n📰 트렌드 분석:\n")
                            it.news.forEach { news ->
                                append("• $news\n")
                            }
                        }
                    },
                    recommendation = buildString {
                        append(baseAnalysis.recommendation)
                        append("\n\n📊 언급된 종목:")
                        stocks.forEach { stock ->
                            append("\n• $stock")
                        }
                        append("\n\n💡 시장 심리:")
                        append("\n• 영상 내 감성: ${analyzeMarketSentiment(investmentContext)}")
                        sectorAnalysis?.let {
                            append("\n\n🏭 섹터 전망:")
                            it.sectors.forEach { sector ->
                                append("\n• $sector")
                            }
                        }
                        trends?.let {
                            append("\n\n🔍 투자 기회:")
                            it.opportunities.forEach { opp ->
                                append("\n• $opp")
                            }
                        }
                    }
                )
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("IntegratedPipeline", "Gemini 시장 분석 실패", e)
            null
        }
    }
    
    /**
     * 컨텍스트에서 키워드 추출
     */
    private fun extractKeywordsFromContext(context: String): List<String> {
        val keywords = mutableListOf<String>()
        val patterns = listOf(
            "AI", "인공지능", "반도체", "전기차", "배터리", 
            "바이오", "메타버스", "블록체인", "수소", "신재생"
        )
        patterns.forEach { pattern ->
            if (context.contains(pattern, ignoreCase = true)) {
                keywords.add(pattern)
            }
        }
        return keywords.take(5) // 최대 5개 키워드
    }
    
    /**
     * 종목에서 섹터 식별
     */
    private fun identifySectorsFromStocks(stocks: List<String>): List<String> {
        val sectors = mutableSetOf<String>()
        stocks.forEach { stock ->
            when {
                stock.contains("전자") || stock.contains("반도체") -> sectors.add("반도체")
                stock.contains("배터리") || stock.contains("에너지") -> sectors.add("2차전지")
                stock.contains("바이오") || stock.contains("제약") -> sectors.add("바이오")
                stock.contains("게임") || stock.contains("엔터") -> sectors.add("엔터테인먼트")
                stock.contains("은행") || stock.contains("증권") -> sectors.add("금융")
                stock.contains("건설") -> sectors.add("건설")
                stock.contains("화학") -> sectors.add("화학")
                stock.contains("자동차") || stock.contains("모빌리티") -> sectors.add("자동차")
            }
        }
        return sectors.toList()
    }
    
    /**
     * 시장 감정 분석
     */
    private fun analyzeMarketSentiment(context: String): String {
        val positiveWords = listOf("상승", "호재", "성장", "긍정", "강세", "돌파")
        val negativeWords = listOf("하락", "악재", "우려", "부정", "약세", "조정")
        
        var positiveCount = 0
        var negativeCount = 0
        
        positiveWords.forEach { if (context.contains(it)) positiveCount++ }
        negativeWords.forEach { if (context.contains(it)) negativeCount++ }
        
        return when {
            positiveCount > negativeCount * 2 -> "매우 긍정적 🔥"
            positiveCount > negativeCount -> "긍정적 📈"
            negativeCount > positiveCount * 2 -> "매우 부정적 ⚠️"
            negativeCount > positiveCount -> "부정적 📉"
            else -> "중립적 ➖"
        }
    }
    
    /**
     * 배치 분석 - 여러 비디오 동시 분석
     */
    suspend fun batchAnalyzeVideos(
        videos: List<VideoInfo>
    ): List<Result<ComprehensiveAnalysisResult>> = withContext(Dispatchers.IO) {
        videos.map { video ->
            async {
                analyzeYouTubeVideo(
                    videoUrl = video.url,
                    videoTitle = video.title,
                    existingSubtitles = video.subtitles
                )
            }
        }.awaitAll()
    }
    
    /**
     * 실시간 스트리밍 분석 (라이브 방송용)
     */
    fun analyzeStreamingAudio(): Flow<StreamingAnalysisUpdate> = flow<StreamingAnalysisUpdate> {
        // 스트리밍 오디오 청크별 처리
        // 구현 예정
    }.flowOn(Dispatchers.IO)
    
    private fun updateProgress(message: String, percentage: Int) {
        _analysisProgress.value = AnalysisProgress(
            message = message,
            percentage = percentage,
            timestamp = System.currentTimeMillis()
        )
    }
    
    private fun isValidTicker(ticker: String): Boolean {
        // 알려진 미국 주식 티커 검증 (간단한 예시)
        val knownTickers = setOf(
            "AAPL", "GOOGL", "MSFT", "AMZN", "TSLA", "META", "NVDA", 
            "AMD", "INTC", "NFLX", "DIS", "PYPL", "SQ", "COIN", "UBER"
        )
        return ticker in knownTickers
    }
}

// 데이터 클래스들
data class ComprehensiveAnalysisResult(
    val videoUrl: String,
    val videoTitle: String,
    val transcription: String,
    val geminiAnalysis: GeminiAnalysisResult,
    val extractedStocks: List<String>,
    val extractedKeywords: List<String>,
    val marketAnalysis: MarketAnalysisResult?,
    val timestamp: Long
)

data class GeminiAnalysisResult(
    val summary: String,
    val investmentInsights: String,
    val riskAssessment: String,
    val confidence: Double,
    val sentimentAnalysis: String = ""
)

data class ExtractedInfo(
    val stocks: List<String>,
    val keywords: List<String>
)

data class VideoInfo(
    val url: String,
    val title: String?,
    val subtitles: String?
)

data class AnalysisProgress(
    val message: String = "",
    val percentage: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class StreamingAnalysisUpdate(
    val chunk: String,
    val analysis: String?,
    val timestamp: Long
)