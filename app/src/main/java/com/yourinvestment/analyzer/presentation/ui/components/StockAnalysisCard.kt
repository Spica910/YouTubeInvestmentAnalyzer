package com.yourinvestment.analyzer.presentation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.domain.usecase.StockMention
import com.yourinvestment.analyzer.presentation.ui.theme.*

@Composable
fun StockAnalysisCard(
    stockMention: StockMention,
    modifier: Modifier = Modifier,
    onInvestClick: ((StockMention) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stockMention.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stockMention.symbol,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    Text(
                        text = stockMention.market,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Recommendation Badge
                RecommendationBadge(
                    recommendation = stockMention.recommendation,
                    confidence = stockMention.confidence
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Key Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MetricItem(
                    label = "목표가",
                    value = stockMention.targetPrice?.let { 
                        "₩${String.format("%,.0f", it)}"
                    } ?: "-",
                    color = PositiveGreen
                )
                
                MetricItem(
                    label = "손절가",
                    value = stockMention.stopLoss?.let { 
                        "₩${String.format("%,.0f", it)}"
                    } ?: "-",
                    color = NegativeRed
                )
                
                MetricItem(
                    label = "투자기간",
                    value = when(stockMention.timeHorizon) {
                        "SHORT" -> "단기"
                        "MEDIUM" -> "중기"
                        "LONG" -> "장기"
                        else -> stockMention.timeHorizon
                    },
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            // Sentiment Bar
            Spacer(modifier = Modifier.height(12.dp))
            SentimentIndicator(sentiment = stockMention.sentiment)
            
            // Expanded Content
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider()
                    
                    // Analysis Reasoning
                    if (stockMention.reasoning.isNotEmpty()) {
                        AnalysisSection(
                            title = "분석 근거",
                            content = stockMention.reasoning,
                            icon = Icons.Default.Analytics
                        )
                    }
                    
                    // Risks
                    if (stockMention.risks.isNotEmpty()) {
                        AnalysisSection(
                            title = "리스크 요인",
                            content = stockMention.risks,
                            icon = Icons.Default.Warning,
                            contentColor = WarningOrange
                        )
                    }
                    
                    // Opportunities
                    if (stockMention.opportunities.isNotEmpty()) {
                        AnalysisSection(
                            title = "기회 요인",
                            content = stockMention.opportunities,
                            icon = Icons.Default.TrendingUp,
                            contentColor = PositiveGreen
                        )
                    }
                    
                    // Technical Indicators
                    if (stockMention.technicalIndicators.isNotEmpty()) {
                        AnalysisSection(
                            title = "기술적 지표",
                            content = stockMention.technicalIndicators,
                            icon = Icons.Default.ShowChart
                        )
                    }
                    
                    // Fundamentals
                    if (stockMention.fundamentals.isNotEmpty()) {
                        AnalysisSection(
                            title = "펀더멘털",
                            content = stockMention.fundamentals,
                            icon = Icons.Default.Assessment
                        )
                    }
                    
                    // Action Button
                    if (onInvestClick != null) {
                        Button(
                            onClick = { onInvestClick(stockMention) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when(stockMention.recommendation) {
                                    "BUY" -> PositiveGreen
                                    "SELL" -> NegativeRed
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        ) {
                            Icon(
                                imageVector = when(stockMention.recommendation) {
                                    "BUY" -> Icons.Default.AddShoppingCart
                                    "SELL" -> Icons.Default.RemoveShoppingCart
                                    else -> Icons.Default.Visibility
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when(stockMention.recommendation) {
                                    "BUY" -> "매수 검토"
                                    "SELL" -> "매도 검토"
                                    else -> "상세 보기"
                                }
                            )
                        }
                    }
                }
            }
            
            // Expand/Collapse Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RecommendationBadge(
    recommendation: String,
    confidence: Double
) {
    val (backgroundColor, textColor, text) = when(recommendation) {
        "BUY" -> Triple(PositiveGreen.copy(alpha = 0.2f), PositiveGreen, "매수")
        "SELL" -> Triple(NegativeRed.copy(alpha = 0.2f), NegativeRed, "매도")
        else -> Triple(NeutralGray.copy(alpha = 0.2f), NeutralGray, "보유")
    }
    
    Column(
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            color = backgroundColor,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
        }
        
        Text(
            text = "신뢰도 ${(confidence * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SentimentIndicator(sentiment: String) {
    val (progress, color, text) = when(sentiment) {
        "긍정" -> Triple(0.8f, PositiveGreen, "긍정적")
        "부정" -> Triple(0.2f, NegativeRed, "부정적")
        else -> Triple(0.5f, NeutralGray, "중립")
    }
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "시장 심리",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
    }
}

@Composable
private fun AnalysisSection(
    title: String,
    content: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = content,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}