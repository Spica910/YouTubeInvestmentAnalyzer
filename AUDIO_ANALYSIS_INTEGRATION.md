# 오디오 분석 통합 가이드

## 개요
YouTube 비디오에서 자막이 없는 경우 오디오를 추출하여 Gemini로 전사하고, Perplexity로 시장 분석을 수행하는 통합 시스템입니다.

## 구조

### 1. 오디오 추출 및 전사
- **AudioExtractionService**: 비디오에서 오디오 추출
- **SpeechToTextService**: Gemini를 사용한 오디오 전사

### 2. 시장 분석
- **PerplexityMarketAnalyzer**: 실시간 시장 정보 및 투자 분석

### 3. 통합 파이프라인
- **IntegratedAnalysisPipeline**: 전체 프로세스 조율
  - 오디오 추출 → Gemini 전사 → 텍스트 정제 → 종목 추출 → Perplexity 시장 분석

## 사용 방법

### 1. API 키 설정
```properties
# local.properties
GEMINI_API_KEY=your_gemini_api_key
YOUTUBE_API_KEY=your_youtube_api_key
PERPLEXITY_API_KEY=your_perplexity_api_key
```

### 2. UseCase 호출
```kotlin
// ViewModel에서 사용
class AnalysisViewModel(
    private val analyzeVideoUseCase: AnalyzeYouTubeVideoUseCase
) : ViewModel() {
    
    fun analyzeVideo(videoId: String) {
        viewModelScope.launch {
            // 오디오 분석 활성화
            val result = analyzeVideoUseCase(
                videoId = videoId,
                useAudioAnalysis = true  // 자막이 없을 때 오디오 분석 사용
            )
            
            // 결과 처리
            result.stockAnalysis?.marketAnalysis?.let { marketData ->
                // Perplexity 시장 분석 결과 활용
                updateMarketInsights(marketData)
            }
        }
    }
}
```

### 3. DependencyProvider 업데이트
```kotlin
// DependencyProvider.kt에 추가
object DependencyProvider {
    
    fun provideAnalyzeYouTubeVideoUseCase(context: Context): AnalyzeYouTubeVideoUseCase {
        return AnalyzeYouTubeVideoUseCase(
            youTubeApiService = provideYouTubeApiService(),
            geminiAnalysisEngine = provideGeminiAnalysisEngine(),
            repository = provideAnalysisRepository(context),
            extractAndAnalyzeStocksUseCase = provideExtractAndAnalyzeStocksUseCase(),
            context = context,
            geminiApiKey = BuildConfig.GEMINI_API_KEY,
            perplexityApiKey = BuildConfig.PERPLEXITY_API_KEY  // BuildConfig에 추가 필요
        )
    }
}
```

### 4. 진행 상황 모니터링
```kotlin
// 분석 진행 상황 추적
val pipeline = IntegratedAnalysisPipeline(
    context = context,
    geminiApiKey = geminiApiKey,
    perplexityApiKey = perplexityApiKey
)

// StateFlow로 진행 상황 관찰
pipeline.analysisProgress.collect { progress ->
    updateUI(
        message = progress.message,
        percentage = progress.percentage
    )
}
```

## 주요 기능

### 1. 자동 오디오 처리
- YouTube 영상에서 자막이 없을 경우 자동으로 오디오 추출
- Gemini를 통한 정확한 한국어 전사
- 화자 구분 및 타임스탬프 포함

### 2. 종목 추출
- 한국 주식 (삼성전자, SK하이닉스 등)
- 미국 주식 티커 (AAPL, GOOGL, TSLA 등)
- 투자 관련 키워드 자동 추출

### 3. Perplexity 시장 분석
- 실시간 주가 정보
- 최신 뉴스 및 공시
- 경쟁사 비교
- 섹터별 분석
- 글로벌 시장 영향 분석

### 4. 배치 처리
```kotlin
// 여러 비디오 동시 분석
val videos = listOf(
    VideoInfo("url1", "제목1", null),
    VideoInfo("url2", "제목2", null)
)

val results = pipeline.batchAnalyzeVideos(videos)
```

## 에러 처리

### 1. 오디오 추출 실패
```kotlin
if (audioExtractionResult.isFailure) {
    // 기존 텍스트 기반 분석으로 폴백
    return analyzeWithLegacyMethod(videoDetails, videoId)
}
```

### 2. API 제한
- Gemini: 요청 제한 시 대기 후 재시도
- Perplexity: 실시간 검색 제한 시 캐시된 데이터 사용

## 향후 개선 사항

1. **YouTube 자막 API 통합**
   - youtube-dl 또는 yt-dlp 라이브러리 연동
   - 자동 생성 자막 활용

2. **오디오 품질 개선**
   - 노이즈 제거
   - 오디오 정규화
   - 다중 화자 분리

3. **실시간 스트리밍 지원**
   - 라이브 방송 실시간 분석
   - 청크 단위 스트리밍 처리

4. **캐싱 및 최적화**
   - 분석 결과 캐싱
   - 중복 요청 방지
   - 배치 처리 최적화

## 테스트

### 단위 테스트
```kotlin
@Test
fun testAudioExtraction() = runTest {
    val service = AudioExtractionService(context)
    val result = service.extractAudioFromYouTube(
        videoUrl = "https://youtube.com/watch?v=...",
        outputPath = "test.mp4"
    )
    
    assertTrue(result.isSuccess)
}
```

### 통합 테스트
```kotlin
@Test
fun testFullPipeline() = runTest {
    val pipeline = IntegratedAnalysisPipeline(
        context = testContext,
        geminiApiKey = testGeminiKey,
        perplexityApiKey = testPerplexityKey
    )
    
    val result = pipeline.analyzeYouTubeVideo(
        videoUrl = testVideoUrl,
        videoTitle = "테스트 비디오"
    )
    
    assertNotNull(result.getOrNull()?.marketAnalysis)
}
```

## 라이선스
이 프로젝트는 MIT 라이선스를 따릅니다.

## 문의
문제가 있거나 개선 사항이 있으면 이슈를 등록해주세요.