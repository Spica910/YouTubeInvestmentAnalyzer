package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.database.entities.VideoAnalysisEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.domain.usecase.AnalyzeYouTubeVideoUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AnalysisViewModel(
    private val repository: AnalysisRepository,
    private val analyzeVideoUseCase: AnalyzeYouTubeVideoUseCase,
    private val youTubeApiService: com.yourinvestment.analyzer.data.api.YouTubeApiService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(AnalysisUiState())
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()
    
    val recentAnalyses = repository.getRecentVideoAnalyses(20)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    private val _selectedChannelId = MutableStateFlow<String?>(null)
    val selectedChannelId: StateFlow<String?> = _selectedChannelId.asStateFlow()
    
    val channelAnalyses = _selectedChannelId.filterNotNull()
        .flatMapLatest { channelId ->
            repository.getVideoAnalysesByChannel(channelId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    // 추적 중인 채널들
    val trackedChannels = repository.getTrackedChannels()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    // 선택된 채널의 비디오들
    private val _channelVideos = MutableStateFlow<List<YouTubeVideo>>(emptyList())
    val channelVideos: StateFlow<List<YouTubeVideo>> = _channelVideos.asStateFlow()
    
    // 필터 상태
    private val _filterState = MutableStateFlow(VideoFilterState())
    val filterState: StateFlow<VideoFilterState> = _filterState.asStateFlow()
    
    fun analyzeVideo(videoUrl: String, useAudioAnalysis: Boolean = false) {
        val videoId = extractVideoId(videoUrl) ?: run {
            _uiState.update { 
                it.copy(error = "올바른 YouTube URL을 입력해주세요")
            }
            return
        }
        
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, error = null) }
            
            try {
                android.util.Log.d("AnalysisViewModel", "Starting analysis - Audio: $useAudioAnalysis")
                
                val result = analyzeVideoUseCase(
                    videoId = videoId,
                    useAudioAnalysis = useAudioAnalysis
                )
                
                android.util.Log.d("AnalysisViewModel", "Analysis completed successfully")
                
                _uiState.update { 
                    it.copy(
                        isAnalyzing = false,
                        lastAnalysisResult = result,
                        lastStockAnalysis = result.stockAnalysis,
                        successMessage = if (useAudioAnalysis) {
                            "오디오 분석이 완료되었습니다!"
                        } else {
                            "비디오 분석이 완료되었습니다!"
                        }
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("AnalysisViewModel", "Analysis failed", e)
                
                _uiState.update { 
                    it.copy(
                        isAnalyzing = false,
                        error = when {
                            e.message?.contains("API") == true -> "API 키를 확인해주세요"
                            e.message?.contains("network", ignoreCase = true) == true -> "네트워크 연결을 확인해주세요"
                            e.message?.contains("비디오") == true -> e.message
                            e.message?.contains("오디오") == true -> "오디오 추출 실패: ${e.message}"
                            e.message?.contains("전사") == true -> "음성 인식 실패: ${e.message}"
                            else -> "분석 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요."
                        }
                    )
                }
            }
        }
    }
    
    fun selectChannel(channelId: String?) {
        _selectedChannelId.value = channelId
        channelId?.let { loadChannelVideos(it) }
    }
    
    fun loadChannelVideos(channelId: String) {
        viewModelScope.launch {
            try {
                val videos = youTubeApiService.getChannelVideos(channelId, maxResults = 30)
                val videoDetails = videos.mapNotNull { video ->
                    youTubeApiService.getVideoDetails(video.videoId)
                }
                _channelVideos.value = videoDetails.map { detail ->
                    YouTubeVideo(
                        id = detail.videoId,
                        title = detail.title,
                        description = detail.description ?: "",
                        thumbnailUrl = detail.thumbnailUrl ?: "",
                        publishedAt = detail.publishedAt.toString(),
                        channelId = channelId,
                        viewCount = detail.viewCount,
                        duration = detail.duration ?: "00:00"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(error = "비디오 로드 실패: ${e.message}")
                }
            }
        }
    }
    
    fun analyzeSelectedVideo(videoId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, error = null) }

            try {
                // 먼저 자막으로 시도, 실패하면 오디오 분석 시도
                val result = try {
                    analyzeVideoUseCase(videoId, useAudioAnalysis = false)
                } catch (e: Exception) {
                    // 자막 없을 경우 오디오 분석 시도
                    android.util.Log.d("AnalysisViewModel", "자막 분석 실패, 오디오 분석 시도: ${e.message}")
                    analyzeVideoUseCase(videoId, useAudioAnalysis = true)
                }

                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        lastAnalysisResult = result,
                        lastStockAnalysis = result.stockAnalysis,
                        successMessage = "비디오 분석 완료!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        error = when {
                            e.message?.contains("API") == true -> "API 키를 확인해주세요"
                            e.message?.contains("network", ignoreCase = true) == true -> "네트워크 연결을 확인해주세요"
                            e.message?.contains("비디오") == true -> e.message
                            e.message?.contains("오디오") == true -> "오디오 추출 실패: ${e.message}"
                            e.message?.contains("전사") == true -> "음성 인식 실패: ${e.message}"
                            else -> "분석 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요."
                        }
                    )
                }
            }
        }
    }
    
    fun updateFilter(filter: VideoFilterState) {
        _filterState.value = filter
    }
    
    fun clearMessages() {
        _uiState.update { 
            it.copy(
                error = null, 
                successMessage = null,
                lastStockAnalysis = null,
                lastAnalysisResult = null
            )
        }
    }
    
    fun deleteAnalysis(analysis: VideoAnalysisEntity) {
        viewModelScope.launch {
            repository.deleteVideoAnalysis(analysis)
        }
    }

    fun loadSavedFiles() {
        viewModelScope.launch {
            try {
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                val files = downloadsDir.listFiles { file ->
                    file.name.startsWith("analysis_") && file.name.endsWith(".txt")
                }?.sortedByDescending { it.lastModified() }?.map { file ->
                    SavedAnalysisFile(
                        name = file.name,
                        path = file.absolutePath,
                        size = file.length(),
                        lastModified = file.lastModified()
                    )
                } ?: emptyList()

                _uiState.update { it.copy(savedFiles = files) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "파일 목록 로드 실패: ${e.message}") }
            }
        }
    }

    fun deleteSavedFile(file: SavedAnalysisFile) {
        viewModelScope.launch {
            try {
                val javaFile = java.io.File(file.path)
                if (javaFile.delete()) {
                    loadSavedFiles()  // 목록 새로고침
                    _uiState.update { it.copy(successMessage = "파일이 삭제되었습니다") }
                } else {
                    _uiState.update { it.copy(error = "파일 삭제 실패") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "파일 삭제 오류: ${e.message}") }
            }
        }
    }

    fun saveAnalysisToFile(analysis: VideoAnalysisEntity) {
        viewModelScope.launch {
            try {
                val fileName = "analysis_${analysis.videoId}_${System.currentTimeMillis()}.txt"
                val content = buildString {
                    appendLine("=" .repeat(60))
                    appendLine("영상 분석 보고서")
                    appendLine("=" .repeat(60))
                    appendLine()
                    appendLine("제목: ${analysis.title}")
                    appendLine("채널: ${analysis.channelId}")
                    appendLine("분석일: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(java.util.Date(analysis.analyzedAt))}")
                    appendLine()
                    appendLine("-".repeat(60))
                    appendLine("전사 내용")
                    appendLine("-".repeat(60))
                    appendLine(analysis.transcript ?: "전사 내용이 없습니다")
                    appendLine()
                    appendLine("-".repeat(60))
                    appendLine("분석 결과")
                    appendLine("-".repeat(60))
                    appendLine(analysis.analysisResult ?: "분석 결과가 없습니다")
                    appendLine()
                    appendLine("-".repeat(60))
                    appendLine("투자 인사이트")
                    appendLine("-".repeat(60))
                    appendLine(analysis.investmentMentions ?: "투자 인사이트가 없습니다")
                    appendLine()
                    appendLine("-".repeat(60))
                    appendLine("주요 토픽")
                    appendLine("-".repeat(60))
                    appendLine(analysis.keyTopics ?: "주요 토픽이 없습니다")
                    appendLine()
                    appendLine("-".repeat(60))
                    appendLine("통계")
                    appendLine("-".repeat(60))
                    appendLine("감정: ${analysis.sentiment}")
                    appendLine("신뢰도: ${((analysis.credibilityScore ?: 0.0) * 100).toInt()}%")
                    appendLine("클릭베이트: ${if (analysis.isClickbait) "감지됨" else "없음"}")
                    appendLine("조회수: ${analysis.viewCount}")
                    analysis.likeCount?.let { appendLine("좋아요: $it") }
                    analysis.commentCount?.let { appendLine("댓글: $it") }
                }

                // 다운로드 폴더에 저장
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                val file = java.io.File(downloadsDir, fileName)
                file.writeText(content)

                _uiState.update {
                    it.copy(successMessage = "파일이 Downloads 폴더에 저장되었습니다: $fileName")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = "파일 저장 실패: ${e.message}")
                }
            }
        }
    }

    private fun extractVideoId(url: String): String? {
        val patterns = listOf(
            "(?:youtube\\.com/watch\\?v=|youtu\\.be/)([^&\\n?#]+)",
            "youtube\\.com/embed/([^&\\n?#]+)",
            "youtube\\.com/v/([^&\\n?#]+)"
        )
        
        patterns.forEach { pattern ->
            val regex = pattern.toRegex()
            val match = regex.find(url)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        
        // If no pattern matches, assume it's already a video ID
        return if (url.length == 11 && !url.contains("/")) url else null
    }
}

data class AnalysisUiState(
    val isAnalyzing: Boolean = false,
    val lastAnalysisResult: com.yourinvestment.analyzer.domain.usecase.VideoAnalysisResult? = null,
    val error: String? = null,
    val successMessage: String? = null,
    val lastStockAnalysis: com.yourinvestment.analyzer.domain.usecase.StockAnalysisResult? = null,
    val savedFiles: List<SavedAnalysisFile> = emptyList()
)

data class YouTubeVideo(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val channelId: String,
    val viewCount: Long,
    val duration: String
)

data class VideoFilterState(
    val sortBy: SortOption = SortOption.RECENT,
    val dateRange: DateRange = DateRange.ALL,
    val minViews: Long = 0
)

enum class SortOption {
    RECENT,
    POPULAR,
    ANALYZED
}

enum class DateRange {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    ALL
}

data class SavedAnalysisFile(
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long
)