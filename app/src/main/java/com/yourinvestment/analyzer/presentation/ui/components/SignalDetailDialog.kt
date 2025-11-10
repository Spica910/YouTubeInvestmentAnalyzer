package com.yourinvestment.analyzer.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import com.yourinvestment.analyzer.presentation.ui.theme.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SignalDetailDialog(
    signal: InvestmentSignalEntity,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "투자 신호 상세",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(signal.createdAt),
                                    ZoneId.systemDefault()
                                ).format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 HH:mm")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "닫기")
                        }
                    }
                }
                
                // Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Asset and Signal Type
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = signal.assetSymbol,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = signal.assetType,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            
                            Surface(
                                color = when (signal.signalType) {
                                    "BUY" -> PositiveGreen
                                    "SELL" -> NegativeRed
                                    else -> NeutralGray
                                }.copy(alpha = 0.2f),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(
                                    text = when (signal.signalType) {
                                        "BUY" -> "매수"
                                        "SELL" -> "매도"
                                        "HOLD" -> "보유"
                                        else -> signal.signalType
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when (signal.signalType) {
                                        "BUY" -> PositiveGreen
                                        "SELL" -> NegativeRed
                                        else -> NeutralGray
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    // Confidence Score
                    Card {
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
                                Text(
                                    text = "신뢰도",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${(signal.confidence * 100).toInt()}%",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = when {
                                        signal.confidence >= 0.8 -> PositiveGreen
                                        signal.confidence >= 0.6 -> WarningOrange
                                        else -> NegativeRed
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { signal.confidence.toFloat() },
                                modifier = Modifier.fillMaxWidth(),
                                color = when {
                                    signal.confidence >= 0.8 -> PositiveGreen
                                    signal.confidence >= 0.6 -> WarningOrange
                                    else -> NegativeRed
                                }
                            )
                        }
                    }
                    
                    // Scores
                    Card {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "세부 점수",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            
                            ScoreItem(
                                label = "기술적 분석",
                                score = signal.technicalScore,
                                icon = Icons.Default.ShowChart
                            )
                            ScoreItem(
                                label = "펀더멘털 분석",
                                score = signal.fundamentalScore,
                                icon = Icons.Default.Analytics
                            )
                            ScoreItem(
                                label = "시장 심리",
                                score = signal.sentimentScore,
                                icon = Icons.Default.Psychology
                            )
                        }
                    }
                    
                    // Reasoning
                    Card {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "분석 근거",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = signal.reasoning,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    
                    // Risk and Time Horizon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "리스크 수준",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = when (signal.riskLevel) {
                                        "LOW" -> "낮음"
                                        "MEDIUM" -> "중간"
                                        "HIGH" -> "높음"
                                        else -> signal.riskLevel
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when (signal.riskLevel) {
                                        "LOW" -> PositiveGreen
                                        "MEDIUM" -> WarningOrange
                                        "HIGH" -> NegativeRed
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Card(
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "투자 기간",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = when (signal.timeHorizon) {
                                        "SHORT" -> "단기"
                                        "MEDIUM" -> "중기"
                                        "LONG" -> "장기"
                                        else -> signal.timeHorizon
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    // Target Price and Stop Loss
                    if (signal.targetPrice != null || signal.stopLoss != null) {
                        Card {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                signal.targetPrice?.let { target ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "목표가",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$${String.format("%.2f", target)}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PositiveGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                
                                signal.stopLoss?.let { stop ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "손절가",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$${String.format("%.2f", stop)}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = NegativeRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("닫기")
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreItem(
    label: String,
    score: Double,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${(score * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        score >= 0.7 -> PositiveGreen
                        score >= 0.4 -> WarningOrange
                        else -> NegativeRed
                    }
                )
            }
            
            LinearProgressIndicator(
                progress = { score.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = when {
                    score >= 0.7 -> PositiveGreen
                    score >= 0.4 -> WarningOrange
                    else -> NegativeRed
                }
            )
        }
    }
}