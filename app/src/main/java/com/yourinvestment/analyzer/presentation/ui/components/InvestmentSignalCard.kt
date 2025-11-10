package com.yourinvestment.analyzer.presentation.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import com.yourinvestment.analyzer.presentation.ui.theme.*

@Composable
fun InvestmentSignalCard(
    signal: InvestmentSignalEntity,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (signal.signalType == "BUY") 
                            Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                        contentDescription = signal.signalType,
                        tint = if (signal.signalType == "BUY") PositiveGreen else NegativeRed
                    )
                    Text(
                        text = signal.assetSymbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    SignalTypeChip(signalType = signal.signalType)
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConfidenceIndicator(confidence = signal.confidence)
                    
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "삭제",
                                tint = NegativeRed.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
            
            Text(
                text = signal.reasoning,
                style = MaterialTheme.typography.bodyMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricItem(
                    label = "Technical",
                    value = "${(signal.technicalScore * 100).toInt()}%"
                )
                MetricItem(
                    label = "Fundamental",
                    value = "${(signal.fundamentalScore * 100).toInt()}%"
                )
                MetricItem(
                    label = "Sentiment",
                    value = "${(signal.sentimentScore * 100).toInt()}%"
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RiskLevelChip(riskLevel = signal.riskLevel)
                TimeHorizonChip(timeHorizon = signal.timeHorizon)
            }
            
            signal.targetPrice?.let { target ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Target: $${String.format("%.2f", target)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PositiveGreen
                    )
                    signal.stopLoss?.let { stop ->
                        Text(
                            text = "Stop Loss: $${String.format("%.2f", stop)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NegativeRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalTypeChip(signalType: String) {
    val (color, text) = when (signalType) {
        "BUY" -> PositiveGreen to "Buy"
        "SELL" -> NegativeRed to "Sell"
        "HOLD" -> NeutralGray to "Hold"
        else -> NeutralGray to signalType
    }
    
    Surface(
        color = color.copy(alpha = 0.2f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ConfidenceIndicator(confidence: Double) {
    val color = when {
        confidence >= 0.8 -> PositiveGreen
        confidence >= 0.6 -> WarningOrange
        else -> NegativeRed
    }
    
    Column(
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "${(confidence * 100).toInt()}%",
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Confidence",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RiskLevelChip(riskLevel: String) {
    val (color, text) = when (riskLevel) {
        "LOW" -> PositiveGreen to "Low Risk"
        "MEDIUM" -> WarningOrange to "Medium Risk"
        "HIGH" -> NegativeRed to "High Risk"
        else -> NeutralGray to riskLevel
    }
    
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
private fun TimeHorizonChip(timeHorizon: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = when (timeHorizon) {
                "SHORT" -> "Short Term"
                "MEDIUM" -> "Medium Term"
                "LONG" -> "Long Term"
                else -> timeHorizon
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}