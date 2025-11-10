package com.yourinvestment.analyzer.data.preferences

data class PromptSettings(
    val geminiApiKeyOverride: String = "",
    val perplexityApiKey: String = "",
    val youtubeApiKeyOverride: String = "",
    val openAiApiKey: String = "",
    val assemblyAiApiKey: String = "",
    val useAudioAnalysis: Boolean = false,
    val autoExtractStocks: Boolean = true,
    val enableMarketAnalysis: Boolean = true,
    
    // Gemini prompts
    val geminiSystemPrompt: String = DefaultPrompts.GEMINI_SYSTEM,
    val geminiSummaryPrompt: String = DefaultPrompts.GEMINI_SUMMARY,
    val geminiInvestmentPrompt: String = DefaultPrompts.GEMINI_INVESTMENT,
    val geminiRiskPrompt: String = DefaultPrompts.GEMINI_RISK,
    val geminiTechnicalPrompt: String = DefaultPrompts.GEMINI_TECHNICAL,
    val geminiTranscriptionPrompt: String = DefaultPrompts.GEMINI_TRANSCRIPTION,
    
    // Perplexity prompts
    val perplexitySystemPrompt: String = DefaultPrompts.PERPLEXITY_SYSTEM,
    val perplexityMarketAnalysisPrompt: String = DefaultPrompts.PERPLEXITY_MARKET_ANALYSIS,
    val perplexityCompetitorPrompt: String = DefaultPrompts.PERPLEXITY_COMPETITOR,
    val perplexitySectorPrompt: String = DefaultPrompts.PERPLEXITY_SECTOR,
    val perplexityTrendsPrompt: String = DefaultPrompts.PERPLEXITY_TRENDS
)