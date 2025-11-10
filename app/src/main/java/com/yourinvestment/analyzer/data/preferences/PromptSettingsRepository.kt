package com.yourinvestment.analyzer.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.promptSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "prompt_settings"
)

class PromptSettingsRepository(
    private val context: Context
) {
    private val dataStore = context.promptSettingsDataStore
    
    // Flow to expose current settings
    val settingsFlow: Flow<PromptSettings> = dataStore.data.map { preferences ->
        PromptSettings(
            geminiApiKeyOverride = preferences[GEMINI_API_KEY] ?: "",
            perplexityApiKey = preferences[PERPLEXITY_API_KEY] ?: "",
            youtubeApiKeyOverride = preferences[YOUTUBE_API_KEY] ?: "",
            openAiApiKey = preferences[OPENAI_API_KEY] ?: "",
            assemblyAiApiKey = preferences[ASSEMBLY_AI_API_KEY] ?: "",
            useAudioAnalysis = preferences[USE_AUDIO_ANALYSIS] ?: false,
            autoExtractStocks = preferences[AUTO_EXTRACT_STOCKS] ?: true,
            enableMarketAnalysis = preferences[ENABLE_MARKET_ANALYSIS] ?: true,
            geminiSystemPrompt = preferences[SYSTEM_PROMPT] ?: DefaultPrompts.GEMINI_SYSTEM,
            geminiSummaryPrompt = preferences[SUMMARY_PROMPT] ?: DefaultPrompts.GEMINI_SUMMARY,
            geminiInvestmentPrompt = preferences[INVESTMENT_INSIGHTS_PROMPT] ?: DefaultPrompts.GEMINI_INVESTMENT,
            geminiRiskPrompt = preferences[RISK_ASSESSMENT_PROMPT] ?: DefaultPrompts.GEMINI_RISK,
            geminiTechnicalPrompt = preferences[TECHNICAL_PROMPT] ?: DefaultPrompts.GEMINI_TECHNICAL,
            geminiTranscriptionPrompt = preferences[TRANSCRIPTION_PROMPT] ?: DefaultPrompts.GEMINI_TRANSCRIPTION,
            perplexitySystemPrompt = preferences[PERPLEXITY_SYSTEM_PROMPT] ?: DefaultPrompts.PERPLEXITY_SYSTEM,
            perplexityMarketAnalysisPrompt = preferences[PERPLEXITY_MARKET_PROMPT] ?: DefaultPrompts.PERPLEXITY_MARKET_ANALYSIS,
            perplexityCompetitorPrompt = preferences[PERPLEXITY_COMPETITOR_PROMPT] ?: DefaultPrompts.PERPLEXITY_COMPETITOR,
            perplexitySectorPrompt = preferences[PERPLEXITY_SECTOR_PROMPT] ?: DefaultPrompts.PERPLEXITY_SECTOR,
            perplexityTrendsPrompt = preferences[PERPLEXITY_TRENDS_PROMPT] ?: DefaultPrompts.PERPLEXITY_TRENDS
        )
    }

    companion object {
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val PERPLEXITY_API_KEY = stringPreferencesKey("perplexity_api_key")
        val YOUTUBE_API_KEY = stringPreferencesKey("youtube_api_key")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val ASSEMBLY_AI_API_KEY = stringPreferencesKey("assembly_ai_api_key")
        val USE_AUDIO_ANALYSIS = booleanPreferencesKey("use_audio_analysis")
        val AUTO_EXTRACT_STOCKS = booleanPreferencesKey("auto_extract_stocks")
        val ENABLE_MARKET_ANALYSIS = booleanPreferencesKey("enable_market_analysis")
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        val SUMMARY_PROMPT = stringPreferencesKey("summary_prompt")
        val SENTIMENT_PROMPT = stringPreferencesKey("sentiment_prompt")
        val INVESTMENT_INSIGHTS_PROMPT = stringPreferencesKey("investment_insights_prompt")
        val CLICKBAIT_DETECTION_PROMPT = stringPreferencesKey("clickbait_detection_prompt")
        val CREDIBILITY_CHECK_PROMPT = stringPreferencesKey("credibility_check_prompt")
        val RISK_ASSESSMENT_PROMPT = stringPreferencesKey("risk_assessment_prompt")
        val TECHNICAL_PROMPT = stringPreferencesKey("technical_prompt")
        val TRANSCRIPTION_PROMPT = stringPreferencesKey("transcription_prompt")
        val PERPLEXITY_SYSTEM_PROMPT = stringPreferencesKey("perplexity_system_prompt")
        val PERPLEXITY_MARKET_PROMPT = stringPreferencesKey("perplexity_market_prompt")
        val PERPLEXITY_COMPETITOR_PROMPT = stringPreferencesKey("perplexity_competitor_prompt")
        val PERPLEXITY_SECTOR_PROMPT = stringPreferencesKey("perplexity_sector_prompt")
        val PERPLEXITY_TRENDS_PROMPT = stringPreferencesKey("perplexity_trends_prompt")
    }

    // API Keys
    val geminiApiKey: Flow<String?> = dataStore.data
        .map { preferences ->
            preferences[GEMINI_API_KEY]
        }

    val perplexityApiKey: Flow<String?> = dataStore.data
        .map { preferences ->
            preferences[PERPLEXITY_API_KEY]
        }

    val openAiApiKey: Flow<String?> = dataStore.data
        .map { preferences ->
            preferences[OPENAI_API_KEY]
        }

    val assemblyAiApiKey: Flow<String?> = dataStore.data
        .map { preferences ->
            preferences[ASSEMBLY_AI_API_KEY]
        }

    // Prompts
    val systemPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[SYSTEM_PROMPT] ?: DefaultPrompts.GEMINI_SYSTEM
        }

    val summaryPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[SUMMARY_PROMPT] ?: DefaultPrompts.GEMINI_SUMMARY
        }

    val sentimentPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[SENTIMENT_PROMPT] ?: DefaultPrompts.GEMINI_SUMMARY
        }

    val investmentInsightsPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[INVESTMENT_INSIGHTS_PROMPT] ?: DefaultPrompts.GEMINI_INVESTMENT
        }

    val clickbaitDetectionPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[CLICKBAIT_DETECTION_PROMPT] ?: DefaultPrompts.GEMINI_SUMMARY
        }

    val credibilityCheckPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[CREDIBILITY_CHECK_PROMPT] ?: DefaultPrompts.GEMINI_SUMMARY
        }

    val riskAssessmentPrompt: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[RISK_ASSESSMENT_PROMPT] ?: DefaultPrompts.GEMINI_RISK
        }

    // Save methods
    suspend fun saveGeminiApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[GEMINI_API_KEY] = apiKey
        }
    }

    suspend fun savePerplexityApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_API_KEY] = apiKey
        }
    }

    suspend fun saveOpenAiApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[OPENAI_API_KEY] = apiKey
        }
    }

    suspend fun saveAssemblyAiApiKey(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[ASSEMBLY_AI_API_KEY] = apiKey
        }
    }

    suspend fun saveSystemPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[SYSTEM_PROMPT] = prompt
        }
    }

    suspend fun saveSummaryPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[SUMMARY_PROMPT] = prompt
        }
    }

    suspend fun saveSentimentPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[SENTIMENT_PROMPT] = prompt
        }
    }

    suspend fun saveInvestmentInsightsPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[INVESTMENT_INSIGHTS_PROMPT] = prompt
        }
    }

    suspend fun saveClickbaitDetectionPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[CLICKBAIT_DETECTION_PROMPT] = prompt
        }
    }

    suspend fun saveCredibilityCheckPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[CREDIBILITY_CHECK_PROMPT] = prompt
        }
    }

    suspend fun saveRiskAssessmentPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[RISK_ASSESSMENT_PROMPT] = prompt
        }
    }

    // New save methods for missing fields
    suspend fun saveGeminiApiKeyOverride(apiKey: String) {
        dataStore.edit { preferences ->
            preferences[GEMINI_API_KEY] = apiKey
        }
    }
    
    suspend fun saveUseAudioAnalysis(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[USE_AUDIO_ANALYSIS] = enabled
        }
    }
    
    suspend fun saveAutoExtractStocks(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[AUTO_EXTRACT_STOCKS] = enabled
        }
    }
    
    suspend fun saveEnableMarketAnalysis(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[ENABLE_MARKET_ANALYSIS] = enabled
        }
    }
    
    suspend fun saveGeminiSystemPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[SYSTEM_PROMPT] = prompt
        }
    }
    
    suspend fun saveGeminiSummaryPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[SUMMARY_PROMPT] = prompt
        }
    }
    
    suspend fun saveGeminiInvestmentPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[INVESTMENT_INSIGHTS_PROMPT] = prompt
        }
    }
    
    suspend fun saveGeminiRiskPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[RISK_ASSESSMENT_PROMPT] = prompt
        }
    }
    
    suspend fun saveGeminiTechnicalPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[TECHNICAL_PROMPT] = prompt
        }
    }
    
    suspend fun saveGeminiTranscriptionPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[TRANSCRIPTION_PROMPT] = prompt
        }
    }
    
    suspend fun savePerplexitySystemPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_SYSTEM_PROMPT] = prompt
        }
    }
    
    suspend fun savePerplexityMarketAnalysisPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_MARKET_PROMPT] = prompt
        }
    }
    
    suspend fun savePerplexityCompetitorPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_COMPETITOR_PROMPT] = prompt
        }
    }
    
    suspend fun savePerplexitySectorPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_SECTOR_PROMPT] = prompt
        }
    }
    
    suspend fun savePerplexityTrendsPrompt(prompt: String) {
        dataStore.edit { preferences ->
            preferences[PERPLEXITY_TRENDS_PROMPT] = prompt
        }
    }
    
    suspend fun resetGeminiPrompts() {
        dataStore.edit { preferences ->
            preferences.remove(SYSTEM_PROMPT)
            preferences.remove(SUMMARY_PROMPT)
            preferences.remove(SENTIMENT_PROMPT)
            preferences.remove(INVESTMENT_INSIGHTS_PROMPT)
            preferences.remove(CLICKBAIT_DETECTION_PROMPT)
            preferences.remove(CREDIBILITY_CHECK_PROMPT)
            preferences.remove(RISK_ASSESSMENT_PROMPT)
            preferences.remove(TECHNICAL_PROMPT)
            preferences.remove(TRANSCRIPTION_PROMPT)
        }
    }
    
    suspend fun resetPerplexityPrompts() {
        dataStore.edit { preferences ->
            preferences.remove(PERPLEXITY_SYSTEM_PROMPT)
            preferences.remove(PERPLEXITY_MARKET_PROMPT)
            preferences.remove(PERPLEXITY_COMPETITOR_PROMPT)
            preferences.remove(PERPLEXITY_SECTOR_PROMPT)
            preferences.remove(PERPLEXITY_TRENDS_PROMPT)
        }
    }

}