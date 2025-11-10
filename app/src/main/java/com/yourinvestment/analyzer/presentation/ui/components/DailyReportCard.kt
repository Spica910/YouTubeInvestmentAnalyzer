package com.yourinvestment.analyzer.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.data.database.entities.DailyReportEntity
import com.yourinvestment.analyzer.presentation.ui.theme.*
import java.time.format.DateTimeFormatter

@Composable
fun DailyReportCard(
    report: DailyReportEntity,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = report.date.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                SentimentChip(sentiment = report.overallSentiment)
            }
            
            Divider()
            
            Section(title = "Summary") {
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Section(title = "Key Insights") {
                Text(
                    text = report.keyInsights,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Section(title = "Recommendations") {
                Text(
                    text = report.recommendations,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
private fun SentimentChip(sentiment: String) {
    val (color, text) = when (sentiment) {
        "POSITIVE" -> PositiveGreen to "Positive"
        "NEGATIVE" -> NegativeRed to "Negative"
        "NEUTRAL" -> NeutralGray to "Neutral"
        else -> NeutralGray to sentiment
    }
    
    Surface(
        color = color.copy(alpha = 0.2f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}