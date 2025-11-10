package com.yourinvestment.analyzer.analysis.engine

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Gemini 기반 시장 분석 엔진
 * Perplexity 대체용 - 컨텍스트 기반 심층 분석 제공
 *
 * 참고: Gemini는 실시간 인터넷 검색을 제한적으로 지원하므로,
 * 사용자가 제공한 영상 컨텍스트와 AI 분석 능력을 활용하여
 * 투자 인사이트를 제공합니다.
 */
class GeminiMarketAnalyzer(
    private val apiKey: String,
    private val systemPrompt: String = DEFAULT_SYSTEM_PROMPT
) {

    companion object {
        private const val TAG = "GeminiMarketAnalyzer"
        private const val MODEL_NAME = "gemini-1.5-flash-latest"

        private const val DEFAULT_SYSTEM_PROMPT = """
당신은 한국 주식시장 전문 투자 애널리스트입니다.

주요 역할:
- 영상 컨텍스트와 제공된 정보를 바탕으로 심층적인 투자 분석 제공
- 기술적 분석과 펀더멘털 분석을 종합한 의견 제시
- 구체적이고 실행 가능한 투자 전략 제안
- 리스크 요인을 명확히 식별하고 대응 방안 제시

분석 원칙:
1. 객관적 데이터 기반 분석
2. 낙관적/보수적 시나리오 모두 고려
3. 명확한 진입/청산 기준 제시
4. 투자자 위험 성향 고려
5. 실전 매매 전략 제공

응답 형식은 간결하고 구조화되어야 하며,
투자자가 즉시 실행할 수 있는 인사이트를 제공해야 합니다.
"""
    }

    private val model by lazy {
        GenerativeModel(
            modelName = MODEL_NAME,
            apiKey = apiKey,
            generationConfig = generationConfig {
                temperature = 0.7f
                topK = 40
                topP = 0.95f
                maxOutputTokens = 8192 // 긴 분석을 위해 증가
            }
        )
    }

    /**
     * 종합적인 시장 분석 수행
     */
    suspend fun analyzeMarket(
        stockSymbols: List<String>,
        context: String,
        analysisType: MarketAnalysisType = MarketAnalysisType.COMPREHENSIVE
    ): Result<MarketAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "시장 분석 시작: ${stockSymbols.joinToString(", ")}")

            val prompt = buildMarketAnalysisPrompt(stockSymbols, context, analysisType)
            Log.d(TAG, "프롬프트 생성 완료, 길이: ${prompt.length}")

            val response = model.generateContent(prompt)
            val analysisText = response.text ?: throw Exception("빈 응답")

            Log.d(TAG, "분석 완료: ${analysisText.length}자")

            val analysis = parseMarketAnalysis(analysisText, stockSymbols)
            Result.success(analysis)

        } catch (e: Exception) {
            Log.e(TAG, "시장 분석 실패", e)
            Result.failure(e)
        }
    }

    /**
     * 트렌드 분석 (영상 기반)
     */
    suspend fun analyzeRealtimeTrends(
        keywords: List<String>,
        videoContext: String,
        timeframe: String = "최근 동향"
    ): Result<TrendAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
영상에서 언급된 다음 키워드들과 관련된 시장 동향을 분석해주세요:
키워드: ${keywords.joinToString(", ")}

영상 컨텍스트:
$videoContext

분석 포함 사항:
1. 주요 트렌드 및 시장 심리
2. 영상에서 제시된 투자 논리의 타당성
3. 관련 섹터 및 종목들의 연관성
4. 잠재적 투자 기회
5. 주의해야 할 리스크 요인

영상 내용을 바탕으로 객관적이고 균형 잡힌 분석을 제공해주세요.
""".trimIndent()

            val response = model.generateContent(prompt)
            val analysisText = response.text ?: throw Exception("빈 응답")

            val trends = parseTrendAnalysis(analysisText)
            Result.success(trends)

        } catch (e: Exception) {
            Log.e(TAG, "트렌드 분석 실패", e)
            Result.failure(e)
        }
    }

    /**
     * 경쟁사 비교 분석
     */
    suspend fun compareCompetitors(
        mainCompany: String,
        competitors: List<String>,
        context: String
    ): Result<CompetitorAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
$mainCompany 와 경쟁사들을 비교 분석해주세요.
경쟁사: ${competitors.joinToString(", ")}

제공된 컨텍스트:
$context

비교 항목:
1. 비즈니스 모델 및 경쟁 우위
2. 재무 지표 비교 (가용한 정보 기반)
3. 시장 포지셔닝
4. 기술력 및 혁신 역량
5. 성장 잠재력
6. 투자 매력도 종합 평가

각 기업의 강점과 약점을 명확히 비교하고,
투자 관점에서 어떤 기업이 더 유망한지 근거와 함께 제시해주세요.
""".trimIndent()

            val response = model.generateContent(prompt)
            val analysisText = response.text ?: throw Exception("빈 응답")

            val comparison = parseCompetitorAnalysis(analysisText)
            Result.success(comparison)

        } catch (e: Exception) {
            Log.e(TAG, "경쟁사 분석 실패", e)
            Result.failure(e)
        }
    }

    /**
     * 섹터 투자 기회 분석
     */
    suspend fun analyzeSectorOpportunities(
        sectors: List<String>,
        marketContext: String
    ): Result<SectorAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
다음 섹터들의 투자 기회를 분석해주세요:
섹터: ${sectors.joinToString(", ")}

시장 컨텍스트:
$marketContext

각 섹터별로 다음을 포함해주세요:
1. 현재 시장 상황 및 밸류에이션
2. 성장 동력 및 촉매제
3. 대표적인 우량주 (구체적 종목명)
4. 섹터별 리스크 요인
5. 투자 시기 및 전략
6. 예상 시나리오 분석

각 섹터의 투자 매력도를 평가하고 우선순위를 제시해주세요.
""".trimIndent()

            val response = model.generateContent(prompt)
            val analysisText = response.text ?: throw Exception("빈 응답")

            val sectorAnalysis = parseSectorAnalysis(analysisText)
            Result.success(sectorAnalysis)

        } catch (e: Exception) {
            Log.e(TAG, "섹터 분석 실패", e)
            Result.failure(e)
        }
    }

    /**
     * 글로벌 이벤트 영향 분석
     */
    suspend fun analyzeGlobalMarketImpact(
        event: String,
        affectedStocks: List<String>,
        context: String
    ): Result<GlobalImpactResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
다음 글로벌 이벤트가 한국 주식시장에 미치는 영향을 분석해주세요:
이벤트: $event
영향받는 종목: ${affectedStocks.joinToString(", ")}

배경 정보:
$context

분석 내용:
1. 직접적 영향 (단기 1-3개월)
2. 간접적 영향 (중장기 6-12개월)
3. 섹터별 영향도 평가
4. 환율 및 원자재 가격 영향
5. 투자 포트폴리오 조정 방안
6. 리스크 관리 전략

각 시나리오별로 대응 전략을 구체적으로 제시해주세요.
""".trimIndent()

            val response = model.generateContent(prompt)
            val analysisText = response.text ?: throw Exception("빈 응답")

            val impact = parseGlobalImpact(analysisText)
            Result.success(impact)

        } catch (e: Exception) {
            Log.e(TAG, "글로벌 영향 분석 실패", e)
            Result.failure(e)
        }
    }

    private fun buildMarketAnalysisPrompt(
        stockSymbols: List<String>,
        context: String,
        analysisType: MarketAnalysisType
    ): String {
        return when (analysisType) {
            MarketAnalysisType.COMPREHENSIVE -> """
다음 종목들에 대한 구체적이고 실행 가능한 투자 분석을 제시해주세요:
종목: ${stockSymbols.joinToString(", ")}

영상/컨텍스트 정보:
$context

【필수 분석 항목】

📊 1. 투자 의견 및 포지션
   • 명확한 투자 의견: 적극매수/매수/보유/관망/매도
   • 투자 근거: 핵심 논리 3가지
   • 적정 투자 비중: 포트폴리오 대비 권장 비율
   • 투자 기간: 단기(1-3개월)/중기(3-6개월)/장기(6-12개월 이상)

💰 2. 가격 목표 및 밸류에이션
   • 현재 적정 가격 수준 평가
   • 목표 수익률 (보수적/기본/낙관적)
   • 밸류에이션 분석 (PER, PBR 등 가용 지표)
   • 진입 시점 및 가격대 제안

🎯 3. 실전 투자 전략
   • 분할 매수 전략 (시점과 비중)
   • 수익 실현 전략 (목표 도달 시)
   • 손실 제한 기준 (손절 라인)
   • 대체 투자 옵션 (유사 종목 2-3개)

📈 4. 시나리오 분석
   • 긍정 시나리오: 조건 및 예상 수익
   • 기본 시나리오: 가장 가능성 높은 전개
   • 부정 시나리오: 리스크 요인 발현 시
   • 각 시나리오별 확률과 대응 전략

⚠️ 5. 리스크 요인 및 대응
   • 핵심 리스크 3가지
   • 모니터링 필요 지표
   • 매도/청산 신호
   • 리스크 헤지 방법

💡 6. 전문가 조언
   • 이 종목의 핵심 투자 포인트
   • 주의사항 및 함정
   • 투자 성공을 위한 체크리스트

⏰ 7. 타이밍 가이드
   • 현재 매수 적기 여부
   • 대기가 필요한 경우 조건
   • 주요 이벤트 및 일정 (실적 발표 등)

【중요】
- 모든 분석은 제공된 컨텍스트를 기반으로 합니다
- 불확실한 부분은 명확히 언급해주세요
- 실행 가능한 구체적인 전략을 제시해주세요
- 과장되지 않은 현실적인 전망을 제공해주세요
""".trimIndent()

            MarketAnalysisType.QUICK -> """
다음 종목에 대한 핵심 투자 포인트를 간략히 정리해주세요:
종목: ${stockSymbols.joinToString(", ")}

컨텍스트:
$context

다음 항목을 간결하게 요약해주세요:
1. 투자 의견 (한 줄)
2. 핵심 매수/매도 근거 (3가지)
3. 목표 수익률 및 기간
4. 주요 리스크 (2가지)
5. 투자 전략 (한 문단)
""".trimIndent()

            MarketAnalysisType.TECHNICAL -> """
다음 종목의 기술적 분석을 수행해주세요:
종목: ${stockSymbols.joinToString(", ")}

컨텍스트 (차트 정보 등):
$context

분석 항목:
1. 현재 추세 및 모멘텀
2. 주요 지지/저항선
3. 거래량 분석
4. 기술적 지표 해석
5. 매매 시그널
6. 진입/청산 타이밍
""".trimIndent()

            MarketAnalysisType.FUNDAMENTAL -> """
다음 종목의 펀더멘털 분석을 수행해주세요:
종목: ${stockSymbols.joinToString(", ")}

컨텍스트:
$context

분석 항목:
1. 비즈니스 모델 및 경쟁력
2. 재무 상태 평가
3. 수익성 및 성장성
4. 밸류에이션
5. 산업 전망
6. 투자 매력도 종합
""".trimIndent()
        }
    }

    private fun parseMarketAnalysis(text: String, stockSymbols: List<String>): MarketAnalysisResult {
        // 간단한 파싱 로직
        return MarketAnalysisResult(
            summary = extractSection(text, listOf("요약", "투자 의견", "핵심 포인트"))
                ?: text.take(500),
            currentStatus = extractSection(text, listOf("현재 상황", "시장 상태"))
                ?: "분석 진행 완료",
            news = extractSection(text, listOf("뉴스", "이슈", "이벤트"))
                ?: "",
            technicalAnalysis = extractSection(text, listOf("기술적 분석", "차트", "추세"))
                ?: "",
            fundamentalAnalysis = extractSection(text, listOf("펀더멘털", "재무", "밸류에이션"))
                ?: "",
            recommendation = extractSection(text, listOf("추천", "의견", "전략"))
                ?: "분석 내용 참고",
            targetPrices = stockSymbols.associateWith { "분석 내용 참고" },
            risks = extractRisks(text),
            confidence = 0.85,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun parseTrendAnalysis(text: String): TrendAnalysisResult {
        return TrendAnalysisResult(
            trends = extractBulletPoints(text),
            news = extractBulletPoints(extractSection(text, listOf("뉴스", "이벤트")) ?: ""),
            marketReaction = extractSection(text, listOf("시장 반응", "영향")) ?: "",
            opportunities = extractBulletPoints(extractSection(text, listOf("기회", "투자 기회")) ?: ""),
            timestamp = System.currentTimeMillis()
        )
    }

    private fun parseCompetitorAnalysis(text: String): CompetitorAnalysisResult {
        return CompetitorAnalysisResult(
            comparison = text,
            winner = extractSection(text, listOf("추천", "매력도", "결론")) ?: "",
            strengths = extractBulletPoints(extractSection(text, listOf("강점", "장점")) ?: ""),
            weaknesses = extractBulletPoints(extractSection(text, listOf("약점", "단점")) ?: ""),
            timestamp = System.currentTimeMillis()
        )
    }

    private fun parseSectorAnalysis(text: String): SectorAnalysisResult {
        return SectorAnalysisResult(
            sectors = extractBulletPoints(text).take(5),
            topPicks = extractBulletPoints(extractSection(text, listOf("수혜주", "추천 종목")) ?: ""),
            risks = extractRisks(text),
            timeline = extractSection(text, listOf("타이밍", "시기", "진입")) ?: "",
            timestamp = System.currentTimeMillis()
        )
    }

    private fun parseGlobalImpact(text: String): GlobalImpactResult {
        return GlobalImpactResult(
            impact = text,
            affectedSectors = extractBulletPoints(extractSection(text, listOf("영향", "섹터")) ?: ""),
            hedgeStrategies = extractBulletPoints(extractSection(text, listOf("대응", "전략", "헤지")) ?: ""),
            timestamp = System.currentTimeMillis()
        )
    }

    // Helper functions
    private fun extractSection(text: String, keywords: List<String>): String? {
        for (keyword in keywords) {
            val pattern = """(?i)${Regex.escape(keyword)}[:\s]*([^\n]+(?:\n(?!\n)[^\n]+)*)""".toRegex()
            val match = pattern.find(text)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }
        return null
    }

    private fun extractRisks(text: String): List<String> {
        val riskSection = extractSection(text, listOf("리스크", "위험", "주의")) ?: return emptyList()
        return riskSection
            .split("\n")
            .filter { it.trim().isNotEmpty() }
            .map { it.trim().removePrefix("-").removePrefix("•").trim() }
            .take(5)
    }

    private fun extractBulletPoints(text: String): List<String> {
        return text
            .split("\n")
            .filter { it.trim().startsWith("-") || it.trim().startsWith("•") || it.trim().matches(Regex("^\\d+\\..*")) }
            .map { it.trim().removePrefix("-").removePrefix("•").replace(Regex("^\\d+\\."), "").trim() }
            .filter { it.isNotEmpty() }
    }
}

// 분석 타입 열거형
enum class MarketAnalysisType {
    COMPREHENSIVE,  // 종합 분석
    QUICK,         // 빠른 분석
    TECHNICAL,     // 기술적 분석
    FUNDAMENTAL    // 펀더멘털 분석
}

// 결과 데이터 클래스들
data class MarketAnalysisResult(
    val summary: String,
    val currentStatus: String,
    val news: String,
    val technicalAnalysis: String,
    val fundamentalAnalysis: String,
    val recommendation: String,
    val targetPrices: Map<String, String>,
    val risks: List<String>,
    val confidence: Double,
    val timestamp: Long
)

data class TrendAnalysisResult(
    val trends: List<String>,
    val news: List<String>,
    val marketReaction: String,
    val opportunities: List<String>,
    val timestamp: Long
)

data class CompetitorAnalysisResult(
    val comparison: String,
    val winner: String,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val timestamp: Long
)

data class SectorAnalysisResult(
    val sectors: List<String>,
    val topPicks: List<String>,
    val risks: List<String>,
    val timeline: String,
    val timestamp: Long
)

data class GlobalImpactResult(
    val impact: String,
    val affectedSectors: List<String>,
    val hedgeStrategies: List<String>,
    val timestamp: Long
)
