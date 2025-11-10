package com.yourinvestment.analyzer.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Switch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yourinvestment.analyzer.data.database.entities.VideoAnalysisEntity
import com.yourinvestment.analyzer.presentation.ui.components.VideoAnalysisCard
import com.yourinvestment.analyzer.presentation.ui.components.VideoAnalysisDetailDialog
import com.yourinvestment.analyzer.presentation.ui.components.StockAnalysisCard
import com.yourinvestment.analyzer.presentation.ui.theme.*
import com.yourinvestment.analyzer.presentation.utils.analysisViewModel
import com.yourinvestment.analyzer.presentation.viewmodel.*
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    viewModel: AnalysisViewModel = analysisViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val recentAnalyses by viewModel.recentAnalyses.collectAsState()
    val trackedChannels by viewModel.trackedChannels.collectAsState()
    val selectedChannelId by viewModel.selectedChannelId.collectAsState()
    val channelVideos by viewModel.channelVideos.collectAsState()
    val filterState by viewModel.filterState.collectAsState()
    
    var showAnalyzeDialog by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showSavedFilesDialog by remember { mutableStateOf(false) }
    var selectedVideoForAnalysis by remember { mutableStateOf<YouTubeVideo?>(null) }
    var selectedAnalysisForDetail by remember { mutableStateOf<VideoAnalysisEntity?>(null) }

    // 분석 상세 다이얼로그 표시
    selectedAnalysisForDetail?.let { analysis ->
        VideoAnalysisDetailDialog(
            analysis = analysis,
            onDismiss = { selectedAnalysisForDetail = null },
            onSaveToFile = {
                viewModel.saveAnalysisToFile(analysis)
                selectedAnalysisForDetail = null
            }
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(
                            text = "영상 분석",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (selectedChannelId != null) {
                            val channel = trackedChannels.find { it.channelId == selectedChannelId }
                            channel?.let {
                                Text(
                                    text = it.channelName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.loadSavedFiles()
                        showSavedFilesDialog = true
                    }) {
                        Icon(Icons.Default.Folder, contentDescription = "저장된 파일")
                    }
                    IconButton(onClick = { showFilterMenu = !showFilterMenu }) {
                        Badge(
                            containerColor = if (filterState != VideoFilterState()) {
                                MaterialTheme.colorScheme.primary
                            } else Color.Transparent
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = "필터")
                        }
                    }
                    IconButton(onClick = { showAnalyzeDialog = true }) {
                        Icon(Icons.Default.PlayCircle, contentDescription = "URL로 분석")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 필터 메뉴
            AnimatedVisibility(visible = showFilterMenu) {
                FilterSection(
                    filterState = filterState,
                    onFilterChange = viewModel::updateFilter,
                    onClose = { showFilterMenu = false }
                )
            }
            
            // 채널 선택 탭
            if (trackedChannels.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedChannelId == null,
                            onClick = { viewModel.selectChannel(null) },
                            label = { Text("전체") }
                        )
                    }
                    items(trackedChannels) { channel ->
                        FilterChip(
                            selected = selectedChannelId == channel.channelId,
                            onClick = { viewModel.selectChannel(channel.channelId) },
                            label = { Text(channel.channelName) },
                            leadingIcon = if (!channel.thumbnailUrl.isNullOrEmpty()) {
                                {
                                    AsyncImage(
                                        model = channel.thumbnailUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            } else null
                        )
                    }
                }
                
                Divider()
            }
            
            // 메인 컨텐츠
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 선택된 채널의 비디오 목록
                if (selectedChannelId != null && channelVideos.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "채널 영상",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${channelVideos.size}개",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    items(
                        items = channelVideos.sortedBy { video ->
                            when (filterState.sortBy) {
                                SortOption.RECENT -> video.publishedAt
                                SortOption.POPULAR -> (-video.viewCount).toString()
                                SortOption.ANALYZED -> video.id // 분석된 순서대로
                            }
                        }
                    ) { video ->
                        VideoCard(
                            video = video,
                            onAnalyze = {
                                selectedVideoForAnalysis = video
                                viewModel.analyzeSelectedVideo(video.id)
                            },
                            isAnalyzed = recentAnalyses.any { it.videoId == video.id }
                        )
                    }
                } else if (selectedChannelId == null) {
                    // 전체 분석 결과
                    if (recentAnalyses.isEmpty()) {
                        item {
                            EmptyAnalysisState(
                                onAnalyze = { showAnalyzeDialog = true }
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "최근 분석",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        items(recentAnalyses.sortedByDescending { it.analyzedAt }) { analysis ->
                            VideoAnalysisCard(
                                analysis = analysis,
                                onClick = { selectedAnalysisForDetail = analysis },
                                onDelete = { viewModel.deleteAnalysis(analysis) }
                            )
                        }
                    }
                } else {
                    // 비디오 로딩 중
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
    
    // URL 분석 다이얼로그
    if (showAnalyzeDialog) {
        AnalyzeVideoDialog(
            isAnalyzing = uiState.isAnalyzing,
            error = uiState.error,
            onAnalyze = { url, useAudio -> 
                viewModel.analyzeVideo(url, useAudioAnalysis = useAudio)
            },
            onDismiss = {
                showAnalyzeDialog = false
                viewModel.clearMessages()
            }
        )
    }
    
    // 분석 중 표시
    if (uiState.isAnalyzing) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("분석 중") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator()
                    Text("영상을 분석하고 있습니다...")
                    selectedVideoForAnalysis?.let {
                        Text(
                            text = it.title,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            confirmButton = { }
        )
    }
    
    // 분석 성공 시 결과 표시
    uiState.successMessage?.let { message ->
        LaunchedEffect(message) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearMessages()
            selectedVideoForAnalysis = null
        }
    }
    
    // 종목 분석 결과 표시
    uiState.lastStockAnalysis?.let { stockAnalysis ->
        if (stockAnalysis.mentionedStocks.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { viewModel.clearMessages() },
                title = { 
                    Text(
                        text = "📊 종목 분석 결과",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 500.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "총 ${stockAnalysis.mentionedStocks.size}개 종목 발견",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        
                        items(stockAnalysis.mentionedStocks) { stock ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stock,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                                )
                            ) {
                                Text(
                                    text = "종목 분석이 완료되었습니다",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearMessages() }) {
                        Text("확인")
                    }
                },
                dismissButton = {
                    // 투자 신호 보기 버튼 (나중에 구현)
                }
            )
        }
    }
    
    // 에러 메시지
    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.clearMessages() },
            title = { Text("오류") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessages() }) {
                    Text("확인")
                }
            }
        )
    }
    
    // 저장된 분석 결과 상세보기
    selectedAnalysisForDetail?.let { analysis ->
        AnalysisDetailDialog(
            analysis = analysis,
            onDismiss = { selectedAnalysisForDetail = null }
        )
    }

    // 저장된 파일 목록 다이얼로그
    if (showSavedFilesDialog) {
        val context = androidx.compose.ui.platform.LocalContext.current
        SavedFilesDialog(
            files = uiState.savedFiles,
            onDismiss = { showSavedFilesDialog = false },
            onDeleteFile = { file -> viewModel.deleteSavedFile(file) },
            onOpenFile = { file ->
                // 파일 열기 기능 - Intent 사용
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        java.io.File(file.path)
                    )
                    intent.setDataAndType(uri, "text/plain")
                    intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    // 오류는 무시 (나중에 개선 가능)
                    android.util.Log.e("AnalysisScreen", "파일 열기 실패", e)
                }
            }
        )
    }
}

@Composable
private fun AnalysisDetailDialog(
    analysis: VideoAnalysisEntity,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = { 
            Column {
                Text(
                    text = "분석 상세 정보",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatAnalysisDate(analysis.analyzedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 비디오 정보
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = analysis.thumbnailUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .width(100.dp)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = analysis.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "채널 ID: ${analysis.channelId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                // AI 분석 요약 - Gemini 음성 내용 정리
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Analytics,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "🤖 Gemini AI 음성 내용 정리",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            // 음성 내용 요약
                            if (!analysis.analysisResult.isNullOrEmpty()) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "🎙️ 영상 내용 요약",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = analysis.analysisResult,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "분석 중...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                // 핵심 주제
                if (!analysis.keyTopics.isNullOrEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = WarningOrange
                                    )
                                    Text(
                                        text = "핵심 주제",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = analysis.keyTopics,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                
                // 투자 언급 - Perplexity 실시간 분석
                if (!analysis.investmentMentions.isNullOrEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ShowChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = PositiveGreen
                                    )
                                    Text(
                                        text = "📊 Perplexity 투자 언급 분석",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                
                                // 투자 언급 상세
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // 종목 언급
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.TrendingUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "언급된 종목",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = analysis.investmentMentions,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        
                                        Divider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                        
                                        // 실시간 시장 동향
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Analytics,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = "실시간 시장 동향",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Perplexity를 통한 실시간 시장 분석 결과가 여기에 표시됩니다",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // 감성 분석 - Perplexity 감정 분석
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Mood,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = "🔮 Perplexity 감정 분석",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                // 전체 감정
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val sentimentEmoji = when(analysis.sentiment) {
                                        "매우긍정" -> "🚀"
                                        "긍정" -> "📈"
                                        "중립" -> "➖"
                                        "부정" -> "📉"
                                        "매우부정" -> "⚠️"
                                        else -> "❓"
                                    }
                                    Text(
                                        text = sentimentEmoji,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Text(
                                        text = analysis.sentiment ?: "중립",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "종합 감정",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                
                                // 신뢰도 지표
                                analysis.credibilityScore?.let { score ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            progress = score.toFloat(),
                                            modifier = Modifier.size(48.dp),
                                            strokeWidth = 4.dp,
                                            color = when {
                                                score >= 0.8 -> PositiveGreen
                                                score >= 0.5 -> MaterialTheme.colorScheme.primary
                                                else -> WarningOrange
                                            }
                                        )
                                        Text(
                                            text = "${(score * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "신뢰도",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                
                                // 클릭베이트 경고
                                if (analysis.isClickbait) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = WarningOrange,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Text(
                                            text = "주의",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = WarningOrange
                                        )
                                        Text(
                                            text = "클릭베이트",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarningOrange
                                        )
                                    }
                                }
                            }
                            
                            // 감정 분석 상세
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "📝 분석 상세",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Perplexity AI가 실시간 데이터를 기반으로 분석한 시장 심리와 투자자 감정입니다",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = {
                    // 공유 기능을 추가할 수 있음
                }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("공유")
                }
                TextButton(onClick = onDismiss) {
                    Text("닫기")
                }
            }
        }
    )
}

@Composable
private fun SentimentIndicator(
    label: String,
    value: Double,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${(value * 100).toInt()}%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatAnalysisDate(timestamp: Long): String {
    val dateTime = LocalDateTime.ofInstant(
        Instant.ofEpochMilli(timestamp),
        ZoneId.systemDefault()
    )
    return dateTime.format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 HH:mm"))
}

@Composable
private fun FilterSection(
    filterState: VideoFilterState,
    onFilterChange: (VideoFilterState) -> Unit,
    onClose: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "필터",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "닫기")
                }
            }
            
            // 정렬 옵션
            Text(
                text = "정렬",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SortOption.values().forEach { option ->
                    FilterChip(
                        selected = filterState.sortBy == option,
                        onClick = { onFilterChange(filterState.copy(sortBy = option)) },
                        label = {
                            Text(
                                when(option) {
                                    SortOption.RECENT -> "최신순"
                                    SortOption.POPULAR -> "인기순"
                                    SortOption.ANALYZED -> "분석순"
                                }
                            )
                        }
                    )
                }
            }
            
            // 기간 필터
            Text(
                text = "기간",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRange.values().forEach { range ->
                    FilterChip(
                        selected = filterState.dateRange == range,
                        onClick = { onFilterChange(filterState.copy(dateRange = range)) },
                        label = {
                            Text(
                                when(range) {
                                    DateRange.TODAY -> "오늘"
                                    DateRange.THIS_WEEK -> "이번 주"
                                    DateRange.THIS_MONTH -> "이번 달"
                                    DateRange.ALL -> "전체"
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: YouTubeVideo,
    onAnalyze: () -> Unit,
    isAnalyzed: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAnalyze() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 썸네일
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier
                    .width(120.dp)
                    .height(67.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            
            // 비디오 정보
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatViewCount(video.viewCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDate(video.publishedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAnalyzed) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = PositiveGreen.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = PositiveGreen
                                )
                                Text(
                                    text = "분석됨",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PositiveGreen
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onAnalyze,
                            modifier = Modifier.height(28.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "분석",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    
                    Text(
                        text = video.duration,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAnalysisState(
    onAnalyze: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Analytics,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "분석된 영상이 없습니다",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "추적 중인 채널을 선택하거나\nURL을 입력하여 영상을 분석하세요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Button(onClick = onAnalyze) {
            Icon(Icons.Default.PlayCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("URL로 분석")
        }
    }
}

@Composable
private fun AnalyzeVideoDialog(
    isAnalyzing: Boolean,
    error: String?,
    onAnalyze: (String, Boolean) -> Unit,  // Boolean 파라미터 추가: 오디오 분석 사용 여부
    onDismiss: () -> Unit
) {
    var videoUrl by remember { mutableStateOf("") }
    var useAudioAnalysis by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("YouTube 영상 분석") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("YouTube 영상 URL을 입력하세요")
                
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it },
                    label = { Text("YouTube URL") },
                    placeholder = { Text("https://youtube.com/watch?v=...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isAnalyzing
                )
                
                // 고급 옵션 토글
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAdvancedOptions = !showAdvancedOptions },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "고급 옵션",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = if (showAdvancedOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
                
                // 고급 옵션 내용
                AnimatedVisibility(visible = showAdvancedOptions) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "오디오 분석 사용",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "자막이 없는 경우 오디오를 추출하여 분석합니다",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = useAudioAnalysis,
                                    onCheckedChange = { useAudioAnalysis = it },
                                    enabled = !isAnalyzing
                                )
                            }
                            
                            if (useAudioAnalysis) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            "오디오 분석은 시간이 더 걸릴 수 있습니다",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                
                if (isAnalyzing) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        Text(if (useAudioAnalysis) "오디오 분석 중..." else "분석 중...")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAnalyze(videoUrl, useAudioAnalysis) },
                enabled = videoUrl.isNotBlank() && !isAnalyzing
            ) {
                Text("분석")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

private fun formatViewCount(count: Long): String {
    return when {
        count >= 100_000_000 -> "${count / 100_000_000}억회"
        count >= 10_000 -> "${count / 10_000}만회"
        count >= 1_000 -> "${count / 1_000}천회"
        else -> "${count}회"
    }
}

private fun formatDate(dateString: String): String {
    return try {
        val instant = Instant.parse(dateString)
        val dateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
        val now = LocalDateTime.now()

        val daysDiff = java.time.Duration.between(dateTime, now).toDays()

        when {
            daysDiff == 0L -> "오늘"
            daysDiff == 1L -> "어제"
            daysDiff < 7 -> "${daysDiff}일 전"
            daysDiff < 30 -> "${daysDiff / 7}주 전"
            daysDiff < 365 -> "${daysDiff / 30}개월 전"
            else -> "${daysDiff / 365}년 전"
        }
    } catch (e: Exception) {
        dateString
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedFilesDialog(
    files: List<SavedAnalysisFile>,
    onDismiss: () -> Unit,
    onDeleteFile: (SavedAnalysisFile) -> Unit,
    onOpenFile: (SavedAnalysisFile) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.8f)
    ) {
        Card(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 헤더
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "저장된 분석 파일",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "닫기")
                    }
                }

                HorizontalDivider()

                // 파일 목록
                if (files.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "저장된 파일이 없습니다",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(files.size) { index ->
                            val file = files[index]
                            SavedFileItem(
                                file = file,
                                onOpen = { onOpenFile(file) },
                                onDelete = { onDeleteFile(file) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedFileItem(
    file: SavedAnalysisFile,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatFileSize(file.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatFileDate(file.lastModified),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "삭제",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}

private fun formatFileDate(timestamp: Long): String {
    val dateTime = LocalDateTime.ofInstant(
        Instant.ofEpochMilli(timestamp),
        ZoneId.systemDefault()
    )
    val now = LocalDateTime.now()

    return when {
        dateTime.toLocalDate() == now.toLocalDate() -> "오늘 ${dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))}"
        dateTime.toLocalDate() == now.toLocalDate().minusDays(1) -> "어제"
        dateTime.isAfter(now.minusDays(7)) -> dateTime.format(DateTimeFormatter.ofPattern("EEEE"))
        else -> dateTime.format(DateTimeFormatter.ofPattern("MM월 dd일"))
    }
}

