package com.yourinvestment.analyzer.domain.model

import java.time.LocalDateTime

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?,
    val preferences: UserPreferences,
    val subscription: SubscriptionPlan,
    val createdAt: LocalDateTime,
    val lastLoginAt: LocalDateTime
)

data class UserPreferences(
    val theme: ThemeMode,
    val language: String,
    val currency: String,
    val notificationsEnabled: Boolean,
    val emailReportsEnabled: Boolean,
    val reportFrequency: ReportFrequency,
    val interestedAssetTypes: Set<AssetType>,
    val riskTolerance: RiskTolerance,
    val analysisDepth: AnalysisDepth
)

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class ReportFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    NEVER
}

enum class RiskTolerance {
    CONSERVATIVE,
    MODERATE,
    AGGRESSIVE
}

enum class AnalysisDepth {
    BASIC,
    INTERMEDIATE,
    ADVANCED
}

data class SubscriptionPlan(
    val type: PlanType,
    val startDate: LocalDateTime,
    val endDate: LocalDateTime?,
    val features: Set<String>,
    val maxChannels: Int,
    val maxPortfolios: Int,
    val apiCallsPerMonth: Int
)

enum class PlanType {
    FREE,
    BASIC,
    PRO,
    ENTERPRISE
}