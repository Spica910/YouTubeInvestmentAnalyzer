package com.yourinvestment.analyzer.plugin.base

data class AnalysisInput(
    val text: String,
    val type: AnalysisType,
    val contentId: String,
    val metadata: Map<String, String> = emptyMap()
)