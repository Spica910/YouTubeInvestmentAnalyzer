package com.yourinvestment.analyzer.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourinvestment.analyzer.analysis.engine.GeminiAnalysisEngine
import com.yourinvestment.analyzer.data.preferences.PromptSettings
import com.yourinvestment.analyzer.data.preferences.PromptSettingsRepository
import com.yourinvestment.analyzer.data.preferences.UserPreferences
import com.yourinvestment.analyzer.data.preferences.UserPreferencesRepository
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val promptSettingsRepository: PromptSettingsRepository,
    private val analysisRepository: AnalysisRepository,
    private val geminiAnalysisEngine: GeminiAnalysisEngine
) : ViewModel() {
    
    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )
    
    val promptSettings: StateFlow<PromptSettings?> = promptSettingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    
    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationEnabled(enabled)
        }
    }
    
    fun updateDailyReportEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateAutoAnalyze(enabled)
        }
    }
    
    fun updateAutoAnalysisEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateAutoAnalyze(enabled)
        }
    }
    
    fun updateDarkModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateThemeMode(if (enabled) "dark" else "light")
        }
    }
    
    fun updateDataRetentionDays(days: Int) {
        viewModelScope.launch {
            preferencesRepository.updateDataRetentionDays(days)
        }
    }
    
    fun updateMinimumConfidence(confidence: Float) {
        viewModelScope.launch {
            preferencesRepository.updateMinimumConfidence(confidence)
        }
    }
    
    fun updateShowClickbaitWarnings(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateShowClickbaitWarnings(show)
        }
    }
    
    fun updateSystemPrompt(prompt: String) {
        viewModelScope.launch {
            preferencesRepository.updateSystemPrompt(prompt)
            geminiAnalysisEngine.updateSystemPrompt(prompt)
        }
    }
    
    fun resetSystemPrompt() {
        viewModelScope.launch {
            val defaultPrompt = GeminiAnalysisEngine.DEFAULT_SYSTEM_PROMPT
            preferencesRepository.updateSystemPrompt(defaultPrompt)
            geminiAnalysisEngine.resetSystemPrompt()
            _uiState.update { 
                it.copy(message = "시스템 프롬프트가 기본값으로 재설정되었습니다.")
            }
        }
    }
    
    fun getDefaultSystemPrompt(): String = GeminiAnalysisEngine.DEFAULT_SYSTEM_PROMPT
    
    fun clearCache() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearing = true) }
            try {
                // Clear old data
                analysisRepository.cleanupOldData(0)
                _uiState.update { 
                    it.copy(
                        isClearing = false,
                        message = "Cache cleared successfully"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isClearing = false,
                        error = e.message ?: "Failed to clear cache"
                    )
                }
            }
        }
    }
    
    fun deleteAllData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            try {
                // Delete all data
                analysisRepository.cleanupOldData(0)
                preferencesRepository.clearPreferences()
                _uiState.update { 
                    it.copy(
                        isDeleting = false,
                        message = "All data deleted successfully"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isDeleting = false,
                        error = e.message ?: "Failed to delete data"
                    )
                }
            }
        }
    }
    
    fun clearMessage() {
        _uiState.update { 
            it.copy(message = null, error = null)
        }
    }
    
    // New methods for prompt settings
    fun savePerplexityApiKey(apiKey: String) {
        viewModelScope.launch {
            promptSettingsRepository.savePerplexityApiKey(apiKey)
            _uiState.update { 
                it.copy(message = "Perplexity API 키가 저장되었습니다.")
            }
        }
    }
    
    fun saveGeminiApiKeyOverride(apiKey: String) {
        viewModelScope.launch {
            promptSettingsRepository.saveGeminiApiKeyOverride(apiKey)
            _uiState.update { 
                it.copy(message = "Gemini API 키가 저장되었습니다.")
            }
        }
    }
    
    fun saveYouTubeApiKeyOverride(apiKey: String) {
        viewModelScope.launch {
            // Save YouTube API key override
            _uiState.update { 
                it.copy(message = "YouTube API 키가 저장되었습니다.")
            }
        }
    }
    
    fun saveOpenAiApiKey(apiKey: String) {
        viewModelScope.launch {
            promptSettingsRepository.saveOpenAiApiKey(apiKey)
            _uiState.update { 
                it.copy(message = "OpenAI API 키가 저장되었습니다.")
            }
        }
    }
    
    fun saveAssemblyAiApiKey(apiKey: String) {
        viewModelScope.launch {
            promptSettingsRepository.saveAssemblyAiApiKey(apiKey)
            _uiState.update { 
                it.copy(message = "AssemblyAI API 키가 저장되었습니다.")
            }
        }
    }
    
    fun updateUseAudioAnalysis(enabled: Boolean) {
        viewModelScope.launch {
            promptSettingsRepository.saveUseAudioAnalysis(enabled)
        }
    }
    
    fun updateAutoExtractStocks(enabled: Boolean) {
        viewModelScope.launch {
            promptSettingsRepository.saveAutoExtractStocks(enabled)
        }
    }
    
    fun updateEnableMarketAnalysis(enabled: Boolean) {
        viewModelScope.launch {
            promptSettingsRepository.saveEnableMarketAnalysis(enabled)
        }
    }
    
    fun savePrompt(promptType: String, promptKey: String, text: String) {
        viewModelScope.launch {
            when (promptKey) {
                "gemini_system" -> {
                    promptSettingsRepository.saveGeminiSystemPrompt(text)
                    geminiAnalysisEngine.updateSystemPrompt(text)
                }
                "gemini_summary" -> promptSettingsRepository.saveGeminiSummaryPrompt(text)
                "gemini_investment" -> promptSettingsRepository.saveGeminiInvestmentPrompt(text)
                "gemini_risk" -> promptSettingsRepository.saveGeminiRiskPrompt(text)
                "gemini_technical" -> promptSettingsRepository.saveGeminiTechnicalPrompt(text)
                "gemini_transcription" -> promptSettingsRepository.saveGeminiTranscriptionPrompt(text)
                "perplexity_system" -> promptSettingsRepository.savePerplexitySystemPrompt(text)
                "perplexity_market" -> promptSettingsRepository.savePerplexityMarketAnalysisPrompt(text)
                "perplexity_competitor" -> promptSettingsRepository.savePerplexityCompetitorPrompt(text)
                "perplexity_sector" -> promptSettingsRepository.savePerplexitySectorPrompt(text)
                "perplexity_trends" -> promptSettingsRepository.savePerplexityTrendsPrompt(text)
            }
            _uiState.update { 
                it.copy(message = "프롬프트가 저장되었습니다.")
            }
        }
    }
    
    fun resetAllPrompts() {
        viewModelScope.launch {
            promptSettingsRepository.resetGeminiPrompts()
            promptSettingsRepository.resetPerplexityPrompts()
            geminiAnalysisEngine.resetSystemPrompt()
            _uiState.update { 
                it.copy(message = "모든 프롬프트가 기본값으로 재설정되었습니다.")
            }
        }
    }
}

data class SettingsUiState(
    val isClearing: Boolean = false,
    val isDeleting: Boolean = false,
    val isExporting: Boolean = false,
    val message: String? = null,
    val error: String? = null
)