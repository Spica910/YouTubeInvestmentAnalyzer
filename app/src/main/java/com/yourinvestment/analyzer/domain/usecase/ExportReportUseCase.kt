package com.yourinvestment.analyzer.domain.usecase

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ExportReportUseCase(
    private val context: Context,
    private val repository: AnalysisRepository
) {
    suspend fun exportAsJson(): ExportResult = withContext(Dispatchers.IO) {
        try {
            val reports = repository.getRecentReports(30).first()
            val signals = repository.getLatestInvestmentSignals(100).first()
            val analyses = repository.getRecentVideoAnalyses(100).first()
            
            val jsonContent = buildString {
                append("{\n")
                append("  \"exportDate\": \"${LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME)}\",\n")
                append("  \"dailyReports\": [\n")
                reports.forEachIndexed { index, report ->
                    append("    {\n")
                    append("      \"date\": \"${report.date}\",\n")
                    append("      \"sentiment\": \"${report.overallSentiment}\",\n")
                    append("      \"summary\": \"${escapeJson(report.summary)}\",\n")
                    append("      \"insights\": \"${escapeJson(report.keyInsights)}\",\n")
                    append("      \"recommendations\": \"${escapeJson(report.recommendations)}\"\n")
                    append("    }")
                    if (index < reports.size - 1) append(",")
                    append("\n")
                }
                append("  ],\n")
                
                append("  \"investmentSignals\": [\n")
                signals.forEachIndexed { index, signal ->
                    append("    {\n")
                    append("      \"asset\": \"${signal.assetSymbol}\",\n")
                    append("      \"type\": \"${signal.signalType}\",\n")
                    append("      \"confidence\": ${signal.confidence},\n")
                    append("      \"reasoning\": \"${escapeJson(signal.reasoning)}\",\n")
                    append("      \"riskLevel\": \"${signal.riskLevel}\"\n")
                    append("    }")
                    if (index < signals.size - 1) append(",")
                    append("\n")
                }
                append("  ],\n")
                
                append("  \"videoAnalyses\": [\n")
                analyses.forEachIndexed { index, analysis ->
                    append("    {\n")
                    append("      \"title\": \"${escapeJson(analysis.title)}\",\n")
                    append("      \"sentiment\": \"${analysis.sentiment ?: "N/A"}\",\n")
                    append("      \"credibility\": ${analysis.credibilityScore ?: 0.0},\n")
                    append("      \"isClickbait\": ${analysis.isClickbait}\n")
                    append("    }")
                    if (index < analyses.size - 1) append(",")
                    append("\n")
                }
                append("  ]\n")
                append("}")
            }
            
            val fileName = "investment_report_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))}.json"
            val file = File(context.cacheDir, fileName)
            file.writeText(jsonContent)
            
            ExportResult.Success(file, "application/json")
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export failed")
        }
    }
    
    suspend fun exportAsCsv(): ExportResult = withContext(Dispatchers.IO) {
        try {
            val signals = repository.getLatestInvestmentSignals(100).first()
            
            val csvContent = buildString {
                // Header
                appendLine("Date,Asset,Signal Type,Confidence,Risk Level,Target Price,Stop Loss,Reasoning")
                
                // Data rows
                signals.forEach { signal ->
                    append("${LocalDateTime.now().format(DateTimeFormatter.ISO_DATE)},")
                    append("${signal.assetSymbol},")
                    append("${signal.signalType},")
                    append("${signal.confidence},")
                    append("${signal.riskLevel},")
                    append("${signal.targetPrice ?: "N/A"},")
                    append("${signal.stopLoss ?: "N/A"},")
                    appendLine("\"${signal.reasoning.replace("\"", "\"\"")}\"")
                }
            }
            
            val fileName = "investment_signals_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))}.csv"
            val file = File(context.cacheDir, fileName)
            file.writeText(csvContent)
            
            ExportResult.Success(file, "text/csv")
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export failed")
        }
    }
    
    suspend fun exportAsMarkdown(): ExportResult = withContext(Dispatchers.IO) {
        try {
            val report = repository.getTodayReport().first()
            val signals = repository.getLatestInvestmentSignals(10).first()
            
            val markdownContent = buildString {
                appendLine("# Investment Analysis Report")
                appendLine()
                appendLine("**Date:** ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy"))}")
                appendLine()
                
                report?.let {
                    appendLine("## Daily Summary")
                    appendLine()
                    appendLine("**Overall Sentiment:** ${it.overallSentiment}")
                    appendLine()
                    appendLine(it.summary)
                    appendLine()
                    
                    appendLine("## Key Insights")
                    appendLine()
                    appendLine(it.keyInsights)
                    appendLine()
                    
                    appendLine("## Recommendations")
                    appendLine()
                    appendLine(it.recommendations)
                    appendLine()
                }
                
                if (signals.isNotEmpty()) {
                    appendLine("## Latest Investment Signals")
                    appendLine()
                    appendLine("| Asset | Signal | Confidence | Risk |")
                    appendLine("|-------|--------|------------|------|")
                    signals.forEach { signal ->
                        appendLine("| ${signal.assetSymbol} | ${signal.signalType} | ${(signal.confidence * 100).toInt()}% | ${signal.riskLevel} |")
                    }
                    appendLine()
                }
                
                appendLine("---")
                appendLine("*Generated by YouTube Investment Analyzer*")
            }
            
            val fileName = "investment_report_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))}.md"
            val file = File(context.cacheDir, fileName)
            file.writeText(markdownContent)
            
            ExportResult.Success(file, "text/markdown")
        } catch (e: Exception) {
            ExportResult.Error(e.message ?: "Export failed")
        }
    }
    
    fun shareFile(file: File, mimeType: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    
    private fun escapeJson(text: String): String {
        return text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
    }
}

sealed class ExportResult {
    data class Success(val file: File, val mimeType: String) : ExportResult()
    data class Error(val message: String) : ExportResult()
}