package com.yourinvestment.analyzer.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "investment_signals")
data class InvestmentSignalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetSymbol: String,
    val assetType: String,
    val signalType: String,
    val confidence: Double,
    val reasoning: String,
    val targetPrice: Double? = null,
    val stopLoss: Double? = null,
    val technicalScore: Double,
    val fundamentalScore: Double,
    val sentimentScore: Double,
    val riskLevel: String,
    val timeHorizon: String,
    val createdAt: Long = System.currentTimeMillis()
)