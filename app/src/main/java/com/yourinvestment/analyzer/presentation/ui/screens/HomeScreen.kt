package com.yourinvestment.analyzer.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourinvestment.analyzer.presentation.ui.components.DailyReportCard
import com.yourinvestment.analyzer.presentation.ui.components.InvestmentSignalCard
import com.yourinvestment.analyzer.presentation.ui.components.SignalDetailDialog
import com.yourinvestment.analyzer.presentation.ui.theme.*
import com.yourinvestment.analyzer.presentation.utils.homeViewModel
import com.yourinvestment.analyzer.presentation.viewmodel.HomeViewModel
import com.yourinvestment.analyzer.data.service.MarketIndex
import com.yourinvestment.analyzer.data.service.MarketStatus
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: androidx.navigation.NavController? = null,
    viewModel: HomeViewModel = homeViewModel()
) {
    val dailyReport by viewModel.dailyReport.collectAsState()
    val latestSignals by viewModel.latestSignals.collectAsState()
    val isGeneratingReport by viewModel.isGeneratingReport.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val marketIndices by viewModel.marketIndices.collectAsState()
    val marketStatus by viewModel.marketStatus.collectAsState()
    
    var selectedSignal by remember { mutableStateOf<com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "투자 대시보드",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM월 dd일 (E)")),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshData() },
                        enabled = !isRefreshing
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "새로고침",
                            tint = if (isRefreshing) MaterialTheme.colorScheme.primary 
                                  else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Market Summary Section
            item {
                MarketSummarySection(marketIndices, marketStatus)
            }
            
            // Quick Actions Section
            item {
                QuickActionsSection(navController)
            }
            
            // Today's Analysis Section
            item {
                TodaysAnalysisSection(
                    dailyReport = dailyReport,
                    isGeneratingReport = isGeneratingReport,
                    onGenerateReport = { viewModel.generateDailyReport() }
                )
            }
            
            // Investment Signals Section
            if (latestSignals.isNotEmpty()) {
                item {
                    InvestmentSignalsSection(
                        signals = latestSignals.take(3),
                        navController = navController,
                        onSignalClick = { signal -> selectedSignal = signal },
                        onSignalDelete = { signal -> viewModel.deleteSignal(signal) }
                    )
                }
            }
            
            // 인기 채널 섹션 삭제
            // item {
            //     HotChannelsSection()
            // }
            
            // Recent Analysis Results
            if (latestSignals.isNotEmpty()) {
                item {
                    RecentAnalysisSection(
                        signals = latestSignals,
                        navController = navController
                    )
                }
            }
        }
    }
    
    // Signal Detail Dialog
    selectedSignal?.let { signal ->
        SignalDetailDialog(
            signal = signal,
            onDismiss = { selectedSignal = null }
        )
    }
}

@Composable
private fun MarketSummarySection(
    marketIndices: List<MarketIndex>,
    marketStatus: MarketStatus
) {
    Column {
        SectionHeader(
            title = "오늘의 시장",
            subtitle = "주요 지수 현황"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (marketIndices.isNotEmpty()) {
                    val kospi = marketIndices.find { it.symbol == "KOSPI" }
                    val kosdaq = marketIndices.find { it.symbol == "KOSDAQ" }
                    val usdKrw = marketIndices.find { it.symbol == "USD/KRW" }
                    val bitcoin = marketIndices.find { it.symbol == "BTC/USD" }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        kospi?.let {
                            MarketIndexCard(
                                title = it.name,
                                value = formatNumber(it.value),
                                change = formatChange(it.changePercent),
                                isPositive = it.changePercent >= 0
                            )
                        }
                        kosdaq?.let {
                            MarketIndexCard(
                                title = it.name,
                                value = formatNumber(it.value),
                                change = formatChange(it.changePercent),
                                isPositive = it.changePercent >= 0
                            )
                        }
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        usdKrw?.let {
                            MarketIndexCard(
                                title = it.name,
                                value = formatNumber(it.value),
                                change = formatChange(it.changePercent),
                                isPositive = it.changePercent >= 0
                            )
                        }
                        bitcoin?.let {
                            MarketIndexCard(
                                title = it.name,
                                value = "$${formatNumber(it.value)}",
                                change = formatChange(it.changePercent),
                                isPositive = it.changePercent >= 0
                            )
                        }
                    }
                } else {
                    // 로딩 상태 표시
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                
                // Market Status Indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (marketStatus.isOpen) PositiveGreen else NeutralGray,
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = marketStatus.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (marketStatus.isOpen) PositiveGreen else NeutralGray,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketIndexCard(
    title: String,
    value: String,
    change: String,
    isPositive: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = change,
            style = MaterialTheme.typography.bodySmall,
            color = if (isPositive) PositiveGreen else NegativeRed,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QuickActionsSection(navController: androidx.navigation.NavController?) {
    val tertiary = MaterialTheme.colorScheme.tertiary
    val primary = MaterialTheme.colorScheme.primary
    
    Column {
        SectionHeader(
            title = "빠른 실행",
            subtitle = "주요 기능에 빠르게 접근"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(
                listOf(
                    QuickAction("영상 분석", Icons.Default.PlayArrow, PositiveGreen, "analysis"),
                    QuickAction("포트폴리오", Icons.Default.AccountBalance, Purple40, "market"),
                    QuickAction("채널 관리", Icons.Default.Subscriptions, tertiary, "channels"),
                    QuickAction("보고서", Icons.Default.Assessment, NeutralGray, "market"),
                    QuickAction("설정", Icons.Default.Settings, primary, "settings")
                )
            ) { action ->
                QuickActionCard(
                    action = action,
                    onClick = {
                        navController?.navigate(action.route)
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    action: QuickAction,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .width(100.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        action.color.copy(alpha = 0.1f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.title,
                    tint = action.color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = action.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TodaysAnalysisSection(
    dailyReport: Any?,
    isGeneratingReport: Boolean,
    onGenerateReport: () -> Unit
) {
    Column {
        SectionHeader(
            title = "오늘의 분석",
            subtitle = "AI가 분석한 투자 인사이트"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        if (dailyReport != null) {
            DailyReportCard(report = dailyReport as com.yourinvestment.analyzer.data.database.entities.DailyReportEntity)
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "오늘의 분석 보고서가 없습니다",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "최신 YouTube 영상을 분석하여\n투자 인사이트를 생성합니다",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Button(
                        onClick = onGenerateReport,
                        enabled = !isGeneratingReport,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isGeneratingReport) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text("분석 중...")
                            }
                        } else {
                            Text("분석 시작")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvestmentSignalsSection(
    signals: List<com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity>,
    navController: androidx.navigation.NavController? = null,
    onSignalClick: (com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity) -> Unit = {},
    onSignalDelete: (com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity) -> Unit = {}
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "투자 신호",
                subtitle = "최신 AI 분석 결과"
            )
            TextButton(
                onClick = { /* Navigate to full list */ }
            ) {
                Text("전체보기")
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            signals.forEach { signal ->
                InvestmentSignalCard(
                    signal = signal,
                    onClick = {
                        onSignalClick(signal)
                    },
                    onDelete = {
                        onSignalDelete(signal)
                    }
                )
            }
        }
    }
}

@Composable
private fun HotChannelsSection() {
    Column {
        SectionHeader(
            title = "인기 채널",
            subtitle = "투자자들이 주목하는 채널"
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HotChannelItem(
                    channelName = "부크부크",
                    subscribers = "47.2만명",
                    trend = "상승",
                    trendColor = PositiveGreen,
                    rank = 1
                )
                Divider()
                HotChannelItem(
                    channelName = "신사임당",
                    subscribers = "32.8만명", 
                    trend = "상승",
                    trendColor = PositiveGreen,
                    rank = 2
                )
                Divider()
                HotChannelItem(
                    channelName = "조던TV",
                    subscribers = "28.1만명",
                    trend = "하락",
                    trendColor = NegativeRed,
                    rank = 3
                )
            }
        }
    }
}

@Composable
private fun HotChannelItem(
    channelName: String,
    subscribers: String,
    trend: String,
    trendColor: Color,
    rank: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(
                        when(rank) {
                            1 -> Color(0xFFFFD700)
                            2 -> Color(0xFFC0C0C0) 
                            3 -> Color(0xFFCD7F32)
                            else -> NeutralGray
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Column {
                Text(
                    text = channelName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "구독자 $subscribers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (trend == "상승") Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                contentDescription = trend,
                tint = trendColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = trend,
                style = MaterialTheme.typography.labelMedium,
                color = trendColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RecentAnalysisSection(
    signals: List<com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity>,
    navController: androidx.navigation.NavController?
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "최근 분석 결과", 
                subtitle = "지난 24시간 분석 요약"
            )
            TextButton(
                onClick = { navController?.navigate("analysis") }
            ) {
                Text("전체보기")
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AnalysisStatItem(
                        title = "분석된 영상",
                        value = "24개",
                        icon = Icons.Default.PlayArrow,
                        color = MaterialTheme.colorScheme.primary
                    )
                    AnalysisStatItem(
                        title = "생성된 신호",
                        value = "${signals.size}개",
                        icon = Icons.Default.TrendingUp,
                        color = PositiveGreen
                    )
                    AnalysisStatItem(
                        title = "평균 신뢰도",
                        value = if (signals.isNotEmpty()) "${(signals.map { it.confidence }.average() * 100).toInt()}%" else "0%",
                        icon = Icons.Default.Assessment,
                        color = WarningOrange
                    )
                }
                
                Divider()
                
                Text(
                    text = "오늘 가장 많이 언급된 종목",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf("삼성전자", "SK하이닉스", "NAVER", "카카오", "LG화학")) { stock ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        ) {
                            Text(
                                text = stock,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisStatItem(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class QuickAction(
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val route: String
)

// 숫자 포맷팅 함수들
private fun formatNumber(value: Double): String {
    return when {
        value >= 10000 -> {
            val df = DecimalFormat("#,##0.00")
            df.format(value)
        }
        value >= 1000 -> {
            val df = DecimalFormat("#,##0.00")
            df.format(value)
        }
        else -> {
            val df = DecimalFormat("#,##0.00")
            df.format(value)
        }
    }
}

private fun formatChange(changePercent: Double): String {
    val df = DecimalFormat("#,##0.00")
    val sign = if (changePercent >= 0) "+" else ""
    return "$sign${df.format(changePercent)}%"
}