package com.yourinvestment.analyzer.presentation.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.yourinvestment.analyzer.data.preferences.PromptSettings
import com.yourinvestment.analyzer.presentation.utils.settingsViewModel
import com.yourinvestment.analyzer.presentation.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = settingsViewModel()
) {
    val userPreferences by viewModel.userPreferences.collectAsState()
    val promptSettings by viewModel.promptSettings.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    
    // Dialog states
    var showSystemPromptDialog by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var showPromptEditorDialog by remember { mutableStateOf(false) }
    
    // Prompt editing states
    var selectedPromptType by remember { mutableStateOf("") }
    var selectedPromptTitle by remember { mutableStateOf("") }
    var editingPromptText by remember { mutableStateOf("") }
    var systemPromptText by remember { mutableStateOf("") }
    
    // Initialize system prompt text when preferences change
    LaunchedEffect(userPreferences.systemPrompt) {
        systemPromptText = userPreferences.systemPrompt.ifEmpty { 
            viewModel.getDefaultSystemPrompt()
        }
    }
    
    // Show snackbar messages
    uiState.message?.let { message ->
        LaunchedEffect(message) {
            // Show snackbar (you can implement this with SnackbarHost if needed)
            viewModel.clearMessage()
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSection(title = "알림") {
                SwitchSetting(
                    title = "알림 사용",
                    subtitle = "투자 신호에 대한 알림 받기",
                    icon = Icons.Default.Notifications,
                    checked = userPreferences.notificationsEnabled,
                    onCheckedChange = { viewModel.updateNotificationsEnabled(it) }
                )
                
                SwitchSetting(
                    title = "일일 리포트",
                    subtitle = "오전 9시에 일일 투자 요약 받기",
                    icon = Icons.Default.Today,
                    checked = userPreferences.dailyReportEnabled,
                    onCheckedChange = { viewModel.updateDailyReportEnabled(it) },
                    enabled = userPreferences.notificationsEnabled
                )
            }
            
            Divider()
            
            SettingsSection(title = "API 설정") {
                ClickableSetting(
                    title = "API 키 관리",
                    subtitle = "Gemini, YouTube API 키 설정",
                    icon = Icons.Default.Key,
                    onClick = { showApiKeyDialog = true }
                )
            }
            
            Divider()
            
            SettingsSection(title = "분석 설정") {
                SwitchSetting(
                    title = "오디오 분석 사용",
                    subtitle = "자막이 없을 때 오디오 추출 및 전사",
                    icon = Icons.Default.MicNone,
                    checked = promptSettings?.useAudioAnalysis ?: true,
                    onCheckedChange = { viewModel.updateUseAudioAnalysis(it) }
                )
                
                SwitchSetting(
                    title = "자동 종목 추출",
                    subtitle = "영상에서 언급된 종목 자동 추출",
                    icon = Icons.Default.Analytics,
                    checked = promptSettings?.autoExtractStocks ?: true,
                    onCheckedChange = { viewModel.updateAutoExtractStocks(it) }
                )
                
                SwitchSetting(
                    title = "시장 분석 활성화",
                    subtitle = "Gemini를 통한 실시간 시장 분석",
                    icon = Icons.Default.TrendingUp,
                    checked = promptSettings?.enableMarketAnalysis ?: true,
                    onCheckedChange = { viewModel.updateEnableMarketAnalysis(it) }
                )
                
                SwitchSetting(
                    title = "자동 분석",
                    subtitle = "추적 중인 채널의 새 영상 자동 분석",
                    icon = Icons.Default.AutoAwesome,
                    checked = userPreferences.autoAnalysisEnabled,
                    onCheckedChange = { viewModel.updateAutoAnalysisEnabled(it) }
                )
                
                SliderSetting(
                    title = "데이터 보관 기간",
                    subtitle = "분석 데이터를 ${userPreferences.dataRetentionDays}일 동안 보관",
                    icon = Icons.Default.Storage,
                    value = userPreferences.dataRetentionDays.toFloat(),
                    onValueChange = { viewModel.updateDataRetentionDays(it.toInt()) },
                    valueRange = 7f..90f,
                    steps = 10
                )
            }
            
            Divider()
            
            SettingsSection(title = "프롬프트 설정") {
                ClickableSetting(
                    title = "Gemini 분석 프롬프트",
                    subtitle = "투자 분석용 Gemini 프롬프트 편집",
                    icon = Icons.Default.Psychology,
                    onClick = {
                        selectedPromptType = "gemini"
                        showPromptEditorDialog = true
                    }
                )

                ClickableSetting(
                    title = "Gemini 시장 분석 프롬프트",
                    subtitle = "시장 분석용 Gemini 프롬프트 편집",
                    icon = Icons.Default.Search,
                    onClick = {
                        selectedPromptType = "gemini_market"
                        showPromptEditorDialog = true
                    }
                )

                ClickableSetting(
                    title = "프롬프트 초기화",
                    subtitle = "모든 프롬프트를 기본값으로 복원",
                    icon = Icons.Default.RestartAlt,
                    onClick = { viewModel.resetAllPrompts() }
                )
            }
            
            Divider()
            
            SettingsSection(title = "외관") {
                SwitchSetting(
                    title = "다크 모드",
                    subtitle = "다크 테마 사용",
                    icon = Icons.Default.DarkMode,
                    checked = userPreferences.darkModeEnabled,
                    onCheckedChange = { viewModel.updateDarkModeEnabled(it) }
                )
            }
            
            Divider()
            
            SettingsSection(title = "데이터 및 개인정보") {
                ClickableSetting(
                    title = "캐시 삭제",
                    subtitle = "임시 파일 및 캐시된 데이터 제거",
                    icon = Icons.Default.ClearAll,
                    onClick = { viewModel.clearCache() }
                )
                
                ClickableSetting(
                    title = "데이터 내보내기",
                    subtitle = "모든 분석 데이터 다운로드",
                    icon = Icons.Default.Download,
                    onClick = { }
                )
                
                ClickableSetting(
                    title = "모든 데이터 삭제",
                    subtitle = "모든 데이터 영구 삭제",
                    icon = Icons.Default.DeleteForever,
                    onClick = { viewModel.deleteAllData() },
                    contentColor = MaterialTheme.colorScheme.error
                )
            }
            
            Divider()
            
            SettingsSection(title = "정보") {
                InfoSetting(
                    title = "버전",
                    value = "1.0.0",
                    icon = Icons.Default.Info
                )
                
                ClickableSetting(
                    title = "서비스 약관",
                    subtitle = "이용약관 확인",
                    icon = Icons.Default.Description,
                    onClick = { }
                )
                
                ClickableSetting(
                    title = "개인정보 처리방침",
                    subtitle = "개인정보 보호 정책 확인",
                    icon = Icons.Default.PrivacyTip,
                    onClick = { }
                )
                
                ClickableSetting(
                    title = "오픈소스 라이센스",
                    subtitle = "서드파티 라이센스 보기",
                    icon = Icons.Default.Code,
                    onClick = { }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // API Key Dialog
    if (showApiKeyDialog) {
        ApiKeyDialog(
            promptSettings = promptSettings,
            onDismiss = { showApiKeyDialog = false },
            onSave = { geminiKey, youtubeKey ->
                if (geminiKey.isNotEmpty()) {
                    viewModel.saveGeminiApiKeyOverride(geminiKey)
                }
                if (youtubeKey.isNotEmpty()) {
                    viewModel.saveYouTubeApiKeyOverride(youtubeKey)
                }
                showApiKeyDialog = false
            }
        )
    }
    
    // Prompt Editor Dialog
    if (showPromptEditorDialog) {
        PromptEditorDialog(
            promptType = selectedPromptType,
            promptSettings = promptSettings,
            onDismiss = { showPromptEditorDialog = false },
            onSelectPrompt = { type, title, text ->
                selectedPromptTitle = title
                editingPromptText = text
            },
            onSave = { type, promptKey, text ->
                viewModel.savePrompt(type, promptKey, text)
                showPromptEditorDialog = false
            }
        )
    }
    
    // Legacy System Prompt Edit Dialog (kept for compatibility)
    if (showSystemPromptDialog) {
        SystemPromptEditDialog(
            currentPrompt = systemPromptText,
            onPromptChange = { systemPromptText = it },
            onDismiss = { showSystemPromptDialog = false },
            onSave = { 
                viewModel.updateSystemPrompt(systemPromptText)
                showSystemPromptDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) 
                    MaterialTheme.colorScheme.onSurfaceVariant 
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    )
}

@Composable
private fun SliderSetting(
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(subtitle) },
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClickableSetting(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    ListItem(
        headlineContent = { 
            Text(
                text = title,
                color = contentColor
            )
        },
        supportingContent = { 
            Text(
                text = subtitle,
                color = contentColor.copy(alpha = 0.7f)
            )
        },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.5f)
            )
        },
        modifier = Modifier.clickable { onClick() }
    )
}

@Composable
private fun InfoSetting(
    title: String,
    value: String,
    icon: ImageVector
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(value) },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApiKeyDialog(
    promptSettings: PromptSettings?,
    onDismiss: () -> Unit,
    onSave: (gemini: String, youtube: String) -> Unit
) {
    var geminiKey by remember { mutableStateOf(promptSettings?.geminiApiKeyOverride ?: "") }
    var youtubeKey by remember { mutableStateOf(promptSettings?.youtubeApiKeyOverride ?: "") }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showYoutubeKey by remember { mutableStateOf(false) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "API 키 관리",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "API 키는 로컬에 안전하게 저장됩니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Gemini API Key Override
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API Key (선택사항)") },
                    placeholder = { Text("기본값 사용 중") },
                    visualTransformation = if (showGeminiKey) 
                        VisualTransformation.None 
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) 
                                    Icons.Default.VisibilityOff 
                                else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // YouTube API Key Override
                OutlinedTextField(
                    value = youtubeKey,
                    onValueChange = { youtubeKey = it },
                    label = { Text("YouTube API Key (선택사항)") },
                    placeholder = { Text("기본값 사용 중") },
                    visualTransformation = if (showYoutubeKey) 
                        VisualTransformation.None 
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showYoutubeKey = !showYoutubeKey }) {
                            Icon(
                                imageVector = if (showYoutubeKey) 
                                    Icons.Default.VisibilityOff 
                                else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("취소")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onSave(geminiKey, youtubeKey) }
                    ) {
                        Text("저장")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromptEditorDialog(
    promptType: String,
    promptSettings: PromptSettings?,
    onDismiss: () -> Unit,
    onSelectPrompt: (type: String, title: String, text: String) -> Unit,
    onSave: (type: String, promptKey: String, text: String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    var editingText by remember { mutableStateOf("") }
    var selectedPromptKey by remember { mutableStateOf("") }
    
    val geminiPrompts = listOf(
        "시스템 프롬프트" to "gemini_system",
        "요약 프롬프트" to "gemini_summary",
        "투자 분석 프롬프트" to "gemini_investment",
        "리스크 평가 프롬프트" to "gemini_risk",
        "기술적 분석 프롬프트" to "gemini_technical",
        "전사 프롬프트" to "gemini_transcription"
    )
    
    val perplexityPrompts = listOf(
        "시스템 프롬프트" to "perplexity_system",
        "시장 분석 프롬프트" to "perplexity_market",
        "경쟁사 분석 프롬프트" to "perplexity_competitor",
        "섹터 분석 프롬프트" to "perplexity_sector",
        "트렌드 분석 프롬프트" to "perplexity_trends"
    )
    
    val prompts = if (promptType == "gemini") geminiPrompts else perplexityPrompts
    
    LaunchedEffect(selectedTab) {
        val (title, key) = prompts[selectedTab]
        selectedPromptKey = key
        editingText = when (key) {
            "gemini_system" -> promptSettings?.geminiSystemPrompt ?: ""
            "gemini_summary" -> promptSettings?.geminiSummaryPrompt ?: ""
            "gemini_investment" -> promptSettings?.geminiInvestmentPrompt ?: ""
            "gemini_risk" -> promptSettings?.geminiRiskPrompt ?: ""
            "gemini_technical" -> promptSettings?.geminiTechnicalPrompt ?: ""
            "gemini_transcription" -> promptSettings?.geminiTranscriptionPrompt ?: ""
            "perplexity_system" -> promptSettings?.perplexitySystemPrompt ?: ""
            "perplexity_market" -> promptSettings?.perplexityMarketAnalysisPrompt ?: ""
            "perplexity_competitor" -> promptSettings?.perplexityCompetitorPrompt ?: ""
            "perplexity_sector" -> promptSettings?.perplexitySectorPrompt ?: ""
            "perplexity_trends" -> promptSettings?.perplexityTrendsPrompt ?: ""
            else -> ""
        }
    }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "${if (promptType == "gemini") "Gemini" else "Perplexity"} 프롬프트 편집",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    prompts.forEachIndexed { index, (title, _) ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = editingText,
                    onValueChange = { editingText = it },
                    label = { Text(prompts[selectedTab].first) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    minLines = 10,
                    maxLines = 30
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            // Reset to default
                            editingText = getDefaultPrompt(selectedPromptKey)
                        }
                    ) {
                        Text("기본값 복원")
                    }
                    
                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("취소")
                        }
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        Button(
                            onClick = { 
                                onSave(promptType, selectedPromptKey, editingText)
                            }
                        ) {
                            Text("저장")
                        }
                    }
                }
            }
        }
    }
}

private fun getDefaultPrompt(promptKey: String): String {
    return when (promptKey) {
        "gemini_system" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_SYSTEM
        "gemini_summary" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_SUMMARY
        "gemini_investment" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_INVESTMENT
        "gemini_risk" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_RISK
        "gemini_technical" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_TECHNICAL
        "gemini_transcription" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.GEMINI_TRANSCRIPTION
        "perplexity_system" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.PERPLEXITY_SYSTEM
        "perplexity_market" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.PERPLEXITY_MARKET_ANALYSIS
        "perplexity_competitor" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.PERPLEXITY_COMPETITOR
        "perplexity_sector" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.PERPLEXITY_SECTOR
        "perplexity_trends" -> com.yourinvestment.analyzer.data.preferences.DefaultPrompts.PERPLEXITY_TRENDS
        else -> ""
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SystemPromptEditDialog(
    currentPrompt: String,
    onPromptChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "시스템 프롬프트 편집",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                Text(
                    text = "AI 분석 엔진의 동작을 제어하는 시스템 프롬프트를 편집할 수 있습니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                OutlinedTextField(
                    value = currentPrompt,
                    onValueChange = onPromptChange,
                    label = { Text("시스템 프롬프트") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    minLines = 10,
                    maxLines = 20
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text("취소")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = onSave
                    ) {
                        Text("저장")
                    }
                }
            }
        }
    }
}

