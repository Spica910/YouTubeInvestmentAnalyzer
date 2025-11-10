package com.yourinvestment.analyzer.data.preferences

/**
 * User preferences data class
 */
data class UserPreferences(
    val notificationsEnabled: Boolean = true,
    val dailyReportEnabled: Boolean = true,
    val autoAnalysisEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val dataRetentionDays: Int = 30,
    val minimumConfidence: Float = 0.5f,
    val showClickbaitWarnings: Boolean = true,
    val systemPrompt: String = ""
)