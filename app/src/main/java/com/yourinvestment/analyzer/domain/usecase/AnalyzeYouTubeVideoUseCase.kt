package com.yourinvestment.analyzer.domain.usecase

import android.content.Context
import com.yourinvestment.analyzer.analysis.engine.GeminiAnalysisEngine
import com.yourinvestment.analyzer.analysis.engine.IntegratedAnalysisPipeline
import com.yourinvestment.analyzer.data.api.YouTubeApiService
import com.yourinvestment.analyzer.data.api.ChannelDetails
import com.yourinvestment.analyzer.data.database.entities.VideoAnalysisEntity
import com.yourinvestment.analyzer.data.database.entities.YouTubeChannelEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.plugin.base.AnalysisInput
import com.yourinvestment.analyzer.plugin.base.AnalysisType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

class AnalyzeYouTubeVideoUseCase(
    private val youTubeApiService: YouTubeApiService,
    private val geminiAnalysisEngine: GeminiAnalysisEngine,
    private val repository: AnalysisRepository,
    private val extractAndAnalyzeStocksUseCase: ExtractAndAnalyzeStocksUseCase? = null,
    private val context: Context? = null,
    private val geminiApiKey: String? = null
) {
    suspend operator fun invoke(
        videoId: String,
        useAudioAnalysis: Boolean = false
    ): VideoAnalysisResult = withContext(Dispatchers.IO) {
        val videoDetails = youTubeApiService.getVideoDetails(videoId)
            ?: throw Exception("비디오 정보를 가져올 수 없습니다. URL을 확인해주세요.")
        
        val channelDetails = youTubeApiService.getChannelDetails(videoDetails.channelId)
        
        // 자막 가져오기 시도
        val subtitles = try {
            youTubeApiService.getVideoSubtitles(videoId)
        } catch (e: Exception) {
            null
        }
        
        // 통합 파이프라인 사용 여부 결정
        val analysisResults =
            if (useAudioAnalysis && context != null && geminiApiKey != null) {
                // 통합 파이프라인 사용 (오디오 분석 포함, Android STT + Gemini 사용)
                val pipeline = IntegratedAnalysisPipeline(
                    context = context,
                    geminiApiKey = geminiApiKey
                )

                val videoUrl = "https://www.youtube.com/watch?v=$videoId"
                val analysisResult = pipeline.analyzeYouTubeVideo(
                    videoUrl = videoUrl,
                    videoTitle = videoDetails.title,
                    existingSubtitles = subtitles
                )

                if (analysisResult.isSuccess) {
                    val result = analysisResult.getOrNull()!!
                    AnalysisResultBundle(
                        summary = result.geminiAnalysis.summary,
                        sentiment = "NEUTRAL",
                        insights = result.geminiAnalysis.investmentInsights,
                        clickbaitResult = "NOT_CLICKBAIT",
                        credibilityResult = "신뢰도: 8/10",
                        extractedStocks = result.extractedStocks,
                        marketAnalysis = result.marketAnalysis,
                        transcript = result.transcription  // 전사 내용 추가
                    )
                } else {
                    // 파이프라인 실패 시 기존 방식 사용
                    analyzeWithLegacyMethod(subtitles, videoDetails, videoId)
                }
            } else {
                // 기존 분석 방식 사용 (자막 전달)
                analyzeWithLegacyMethod(subtitles, videoDetails, videoId)
            }
        
        val summary = analysisResults.summary
        val sentiment = analysisResults.sentiment
        val insights = analysisResults.insights
        val clickbaitResult = analysisResults.clickbaitResult
        val credibilityResult = analysisResults.credibilityResult
        val extractedStocks = analysisResults.extractedStocks
        val marketAnalysis = analysisResults.marketAnalysis
        val finalTranscript = analysisResults.transcript ?: subtitles  // 전사 내용 우선, 없으면 자막 사용
        
        // 종목 분석 추가 (레거시 방식)
        val stockAnalysis = if (extractedStocks != null && extractedStocks.isNotEmpty()) {
            // 통합 파이프라인에서 추출된 종목 사용
            StockAnalysisResult(
                mentionedStocks = extractedStocks,
                stockDetails = emptyList(),
                marketAnalysis = marketAnalysis
            )
        } else {
            // 기존 종목 분석 사용
            extractAndAnalyzeStocksUseCase?.let {
                try {
                    val detailedResult = it.invoke(
                        videoTitle = videoDetails.title,
                        videoDescription = videoDetails.description
                    )
                    // DetailedStockAnalysisResult를 StockAnalysisResult로 변환
                    StockAnalysisResult(
                        mentionedStocks = detailedResult.mentionedStocks.map { stock -> stock.name },
                        stockDetails = emptyList(),
                        marketAnalysis = null
                    )
                } catch (e: Exception) {
                    null
                }
            }
        }
        
        val credibilityScore = extractCredibilityScore(credibilityResult)
        val isClickbait = clickbaitResult?.contains("CLICKBAIT_DETECTED") == true
        
        channelDetails?.let { channel ->
            val channelEntity = YouTubeChannelEntity(
                channelId = channel.channelId,
                channelName = channel.title,
                description = channel.description,
                subscriberCount = channel.subscriberCount,
                videoCount = channel.videoCount,
                thumbnailUrl = channel.thumbnailUrl,
                credibilityScore = credibilityScore
            )
            repository.saveChannel(channelEntity)
        }
        
        val analysisEntity = VideoAnalysisEntity(
            videoId = videoId,
            channelId = videoDetails.channelId,
            title = videoDetails.title,
            description = videoDetails.description,
            thumbnailUrl = videoDetails.thumbnailUrl,
            publishedAt = videoDetails.publishedAt,
            duration = videoDetails.duration,
            viewCount = videoDetails.viewCount,
            likeCount = videoDetails.likeCount,
            commentCount = videoDetails.commentCount,
            transcript = finalTranscript, // 전사 내용 또는 자막 저장
            analysisResult = summary ?: "",
            sentiment = sentiment ?: "NEUTRAL",
            keyTopics = extractKeyTopics(insights),
            investmentMentions = insights ?: "",
            credibilityScore = credibilityScore,
            isClickbait = isClickbait
        )
        
        repository.saveVideoAnalysis(analysisEntity)
        
        VideoAnalysisResult(
            videoAnalysis = analysisEntity,
            channel = channelDetails,
            summary = summary ?: "",
            sentiment = sentiment ?: "NEUTRAL",
            investmentInsights = insights ?: "",
            credibilityScore = credibilityScore,
            isClickbait = isClickbait,
            stockAnalysis = stockAnalysis
        )
    }
    
    private fun extractCredibilityScore(credibilityResult: String?): Double {
        credibilityResult?.let {
            val regex = """(\d+\.?\d*)/10""".toRegex()
            val match = regex.find(it)
            match?.groupValues?.get(1)?.toDoubleOrNull()?.let { score ->
                return score / 10.0
            }
        }
        return 0.5
    }
    
    private suspend fun analyzeWithLegacyMethod(
        subtitles: String?,
        videoDetails: Any,
        videoId: String
    ): AnalysisResultBundle = withContext(Dispatchers.IO) {
        val analysisText = if (!subtitles.isNullOrEmpty()) {
            subtitles  // 자막이 있으면 자막 사용
        } else {
            buildString {
                append("Video Title: ")
                append((videoDetails as? com.yourinvestment.analyzer.data.api.VideoDetails)?.title ?: "Unknown")
                append("\n\n")
                append("Description: ")
                append((videoDetails as? com.yourinvestment.analyzer.data.api.VideoDetails)?.description ?: "No description")
            }
        }
        
        val analysisInputs = listOf(
            async { 
                geminiAnalysisEngine.analyze(
                    AnalysisInput(
                        text = analysisText,
                        type = AnalysisType.SUMMARY,
                        contentId = videoId
                    )
                )
            },
            async {
                geminiAnalysisEngine.analyze(
                    AnalysisInput(
                        text = analysisText,
                        type = AnalysisType.SENTIMENT,
                        contentId = videoId
                    )
                )
            },
            async {
                geminiAnalysisEngine.analyze(
                    AnalysisInput(
                        text = analysisText,
                        type = AnalysisType.INVESTMENT_INSIGHTS,
                        contentId = videoId
                    )
                )
            },
            async {
                geminiAnalysisEngine.analyze(
                    AnalysisInput(
                        text = analysisText,
                        type = AnalysisType.CLICKBAIT_DETECTION,
                        contentId = videoId
                    )
                )
            },
            async {
                geminiAnalysisEngine.analyze(
                    AnalysisInput(
                        text = analysisText,
                        type = AnalysisType.CREDIBILITY_CHECK,
                        contentId = videoId
                    )
                )
            }
        )
        
        val results = analysisInputs.map { it.await() }

        AnalysisResultBundle(
            summary = results.find { it.type == AnalysisType.SUMMARY }?.result,
            sentiment = results.find { it.type == AnalysisType.SENTIMENT }?.result,
            insights = results.find { it.type == AnalysisType.INVESTMENT_INSIGHTS }?.result,
            clickbaitResult = results.find { it.type == AnalysisType.CLICKBAIT_DETECTION }?.result,
            credibilityResult = results.find { it.type == AnalysisType.CREDIBILITY_CHECK }?.result,
            extractedStocks = null,
            marketAnalysis = null,
            transcript = subtitles  // 자막 내용 전달
        )
    }
    
    private fun extractKeyTopics(insights: String?): String {
        insights?.let {
            val topics = mutableListOf<String>()
            if (it.contains("AI", ignoreCase = true)) topics.add("AI")
            if (it.contains("crypto", ignoreCase = true)) topics.add("Cryptocurrency")
            if (it.contains("stock", ignoreCase = true)) topics.add("Stocks")
            if (it.contains("real estate", ignoreCase = true)) topics.add("Real Estate")
            if (it.contains("forex", ignoreCase = true)) topics.add("Forex")
            if (it.contains("commodity", ignoreCase = true)) topics.add("Commodities")
            return topics.joinToString(", ")
        }
        return ""
    }
}

data class VideoAnalysisResult(
    val videoAnalysis: VideoAnalysisEntity,
    val channel: ChannelDetails?,
    val summary: String,
    val sentiment: String,
    val investmentInsights: String,
    val credibilityScore: Double,
    val isClickbait: Boolean,
    val stockAnalysis: StockAnalysisResult? = null
)

// 분석 결과를 묶는 데이터 클래스
private data class AnalysisResultBundle(
    val summary: String?,
    val sentiment: String?,
    val insights: String?,
    val clickbaitResult: String?,
    val credibilityResult: String?,
    val extractedStocks: List<String>?,
    val marketAnalysis: Any?,
    val transcript: String?  // 전사 내용 또는 자막
)

// StockAnalysisResult 데이터 클래스 추가
data class StockAnalysisResult(
    val mentionedStocks: List<String>,
    val stockDetails: List<Any>,
    val marketAnalysis: Any? = null
)