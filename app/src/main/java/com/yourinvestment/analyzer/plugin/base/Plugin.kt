package com.yourinvestment.analyzer.plugin.base

interface Plugin {
    val id: String
    val name: String
    val version: String
    val description: String
    val capabilities: Set<PluginCapability>
    
    suspend fun initialize()
    suspend fun shutdown()
    fun isEnabled(): Boolean
}

enum class PluginCapability {
    CONTENT_FETCH,
    TRANSCRIPTION,
    ANALYSIS,
    SIGNAL_GENERATION,
    DATA_EXPORT,
    NOTIFICATION,
    VISUALIZATION
}

interface ContentSourcePlugin : Plugin {
    suspend fun fetchContent(params: Map<String, Any>): ContentResult
}

data class ContentResult(
    val content: String,
    val metadata: Map<String, Any>,
    val success: Boolean,
    val error: String? = null
)