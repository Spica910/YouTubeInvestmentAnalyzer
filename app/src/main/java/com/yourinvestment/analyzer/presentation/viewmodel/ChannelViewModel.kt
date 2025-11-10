package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.data.api.ChannelSearchResult
import com.yourinvestment.analyzer.data.api.YouTubeApiService
import com.yourinvestment.analyzer.data.database.entities.YouTubeChannelEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChannelViewModel(
    private val repository: AnalysisRepository,
    private val youTubeApiService: YouTubeApiService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ChannelUiState())
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()
    
    // 메모리 캐시 추가
    private val _cachedChannels = MutableStateFlow<List<YouTubeChannelEntity>>(emptyList())
    
    val trackedChannels = repository.getTrackedChannels()
        .onEach { channels ->
            // 데이터베이스에서 가져온 채널을 캐시에 저장
            if (channels.isNotEmpty()) {
                _cachedChannels.value = channels
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,  // 항상 활성 상태 유지
            initialValue = _cachedChannels.value  // 캐시된 값으로 초기화
        )
    
    fun searchChannels(query: String) {
        if (query.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchError = null) }
            
            try {
                // 채널 검색 API 사용
                val searchResults = youTubeApiService.searchChannels(
                    query = query,
                    maxResults = 15  // 더 많은 결과 표시
                )
                
                // 이미 추적 중인 채널 ID 목록
                val trackedIds = trackedChannels.value.map { it.channelId }.toSet()
                
                _uiState.update { 
                    it.copy(
                        isSearching = false,
                        searchResults = searchResults,
                        trackedChannelIds = trackedIds,
                        searchQuery = query
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isSearching = false,
                        searchError = "검색 실패: ${e.message}"
                    )
                }
            }
        }
    }
    
    fun addChannelQuick(channelSearchResult: ChannelSearchResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAddingChannel = channelSearchResult.channelId) }
            
            try {
                // 채널 상세 정보 가져오기
                val channelDetails = youTubeApiService.getChannelDetails(channelSearchResult.channelId)
                
                if (channelDetails != null) {
                    val channelEntity = YouTubeChannelEntity(
                        channelId = channelDetails.channelId,
                        channelName = channelDetails.title,
                        description = channelDetails.description,
                        subscriberCount = channelDetails.subscriberCount,
                        videoCount = channelDetails.videoCount,
                        thumbnailUrl = channelDetails.thumbnailUrl,
                        isTracked = true,
                        credibilityScore = calculateInitialCredibility(
                            channelDetails.subscriberCount,
                            channelDetails.videoCount
                        )
                    )
                    
                    repository.saveChannel(channelEntity)
                    
                    // UI 업데이트
                    val updatedTrackedIds = _uiState.value.trackedChannelIds + channelSearchResult.channelId
                    _uiState.update {
                        it.copy(
                            trackedChannelIds = updatedTrackedIds,
                            isAddingChannel = null,
                            lastAddedChannelId = channelSearchResult.channelId
                        )
                    }
                    
                    // 성공 메시지
                    showMessage("${channelSearchResult.channelTitle} 채널이 추가되었습니다!")
                } else {
                    throw Exception("채널 정보를 가져올 수 없습니다")
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        error = "채널 추가 실패: ${e.message}",
                        isAddingChannel = null
                    )
                }
            }
        }
    }
    
    fun removeChannel(channelId: String) {
        viewModelScope.launch {
            // 채널을 완전히 삭제
            repository.deleteChannel(channelId)
            
            val updatedTrackedIds = _uiState.value.trackedChannelIds - channelId
            _uiState.update {
                it.copy(trackedChannelIds = updatedTrackedIds)
            }
            
            showMessage("채널이 삭제되었습니다")
        }
    }
    
    fun toggleChannelTracking(channelId: String, isTracked: Boolean) {
        viewModelScope.launch {
            repository.updateChannelTracking(channelId, isTracked)
            
            // 추적 상태만 변경, trackedChannelIds는 변경하지 않음
            // (UI는 isTracked 플래그로 표시됨)
            
            showMessage(if (isTracked) "알림이 켜졌습니다" else "알림이 꺼졌습니다")
        }
    }
    
    fun clearSearch() {
        _uiState.update { 
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                searchError = null
            )
        }
    }
    
    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
    
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
    
    private fun showMessage(msg: String) {
        _uiState.update { it.copy(message = msg) }
    }
    
    private fun calculateInitialCredibility(subscriberCount: Long, videoCount: Long): Double {
        val subscriberScore = when {
            subscriberCount >= 1_000_000 -> 0.9
            subscriberCount >= 100_000 -> 0.7
            subscriberCount >= 10_000 -> 0.5
            subscriberCount >= 1_000 -> 0.3
            else -> 0.1
        }
        
        val videoScore = when {
            videoCount >= 500 -> 0.9
            videoCount >= 100 -> 0.7
            videoCount >= 50 -> 0.5
            videoCount >= 10 -> 0.3
            else -> 0.1
        }
        
        return (subscriberScore * 0.7 + videoScore * 0.3)
    }
}

data class ChannelUiState(
    val isSearching: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<ChannelSearchResult> = emptyList(),
    val trackedChannelIds: Set<String> = emptySet(),
    val searchError: String? = null,
    val error: String? = null,
    val message: String? = null,
    val isAddingChannel: String? = null,  // 추가 중인 채널 ID
    val lastAddedChannelId: String? = null  // 마지막으로 추가된 채널 ID
)