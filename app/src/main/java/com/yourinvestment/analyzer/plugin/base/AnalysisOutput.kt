package com.yourinvestment.analyzer.plugin.base

data class AnalysisOutput(
    val type: AnalysisType,
    val contentId: String,
    val result: String,
    val confidence: Double,
    val metadata: Map<String, Any> = emptyMap()
)