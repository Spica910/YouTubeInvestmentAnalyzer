package com.yourinvestment.analyzer.plugin.base

interface AnalysisEngine {
    suspend fun analyze(input: AnalysisInput): AnalysisOutput
    suspend fun batchAnalyze(inputs: List<AnalysisInput>): List<AnalysisOutput>
    fun getSupportedTypes(): Set<AnalysisType>
    fun getEngineInfo(): EngineInfo
}

data class EngineInfo(
    val name: String,
    val version: String,
    val description: String,
    val capabilities: List<String>
)