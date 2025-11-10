package com.yourinvestment.analyzer.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourinvestment.analyzer.presentation.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

data class ChartData(
    val label: String,
    val value: Float,
    val color: Color
)

@Composable
fun PieChart(
    data: List<ChartData>,
    modifier: Modifier = Modifier
) {
    val total = remember(data) { data.sumOf { it.value.toDouble() }.toFloat() }
    val angles = remember(data) {
        var currentAngle = -90f
        data.map { item ->
            val angle = (item.value / total) * 360f
            val result = currentAngle to angle
            currentAngle += angle
            result
        }
    }
    
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(200.dp)
                .padding(16.dp)
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            
            data.forEachIndexed { index, chartData ->
                val (startAngle, sweepAngle) = angles[index]
                
                drawArc(
                    color = chartData.color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2)
                )
                
                // Draw percentage text
                if (sweepAngle > 20f) {
                    val percentage = (chartData.value / total * 100).toInt()
                    val textAngle = Math.toRadians((startAngle + sweepAngle / 2).toDouble())
                    val textX = center.x + (radius * 0.7f * cos(textAngle)).toFloat()
                    val textY = center.y + (radius * 0.7f * sin(textAngle)).toFloat()
                    
                    drawContext.canvas.nativeCanvas.apply {
                        drawText(
                            "$percentage%",
                            textX,
                            textY,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = 12.sp.toPx()
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                        )
                    }
                }
            }
        }
        
        // Legend
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            data.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .graphicsLayer {
                                shape = androidx.compose.ui.graphics.RectangleShape
                                clip = true
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = item.color)
                        }
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "${(item.value / total * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun LineChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary
) {
    if (data.isEmpty()) return
    
    val maxValue = remember(data) { data.maxOf { it.second } }
    val minValue = remember(data) { data.minOf { it.second } }
    val range = maxValue - minValue
    
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(16.dp)
    ) {
        val xStep = size.width / (data.size - 1).coerceAtLeast(1)
        val points = data.mapIndexed { index, (_, value) ->
            val x = index * xStep
            val y = size.height - ((value - minValue) / range * size.height)
            Offset(x, y)
        }
        
        // Draw grid lines
        val gridLineColor = Color.Gray.copy(alpha = 0.2f)
        for (i in 0..4) {
            val y = size.height * i / 4
            drawLine(
                color = gridLineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        
        // Draw line
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val controlX = (prev.x + curr.x) / 2
                cubicTo(
                    controlX, prev.y,
                    controlX, curr.y,
                    curr.x, curr.y
                )
            }
        }
        
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx())
        )
        
        // Draw points
        points.forEach { point ->
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = point
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = point
            )
        }
    }
}

@Composable
fun BarChart(
    data: List<ChartData>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return
    
    val maxValue = remember(data) { data.maxOf { it.value } }
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { item ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .fillMaxHeight()
                        .weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(32.dp)
                            .fillMaxHeight((item.value / maxValue).coerceIn(0f, 1f))
                    ) {
                        drawRoundRect(
                            color = item.color,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                        )
                    }
                }
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SentimentGauge(
    sentiment: String,
    score: Float,
    modifier: Modifier = Modifier
) {
    val color = when (sentiment) {
        "POSITIVE" -> PositiveGreen
        "NEGATIVE" -> NegativeRed
        else -> NeutralGray
    }
    
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .size(150.dp)
                .padding(8.dp)
        ) {
            val strokeWidth = 20.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2
            val center = Offset(size.width / 2, size.height / 2)
            
            // Background arc
            drawArc(
                color = Color.Gray.copy(alpha = 0.2f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            
            // Value arc
            drawArc(
                color = color,
                startAngle = 135f,
                sweepAngle = 270f * score,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            
            // Center text
            drawContext.canvas.nativeCanvas.apply {
                drawText(
                    "${(score * 100).toInt()}%",
                    center.x,
                    center.y,
                    android.graphics.Paint().apply {
                        this.color = color.toArgb()
                        textSize = 24.sp.toPx()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                )
            }
        }
        
        Text(
            text = sentiment,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}