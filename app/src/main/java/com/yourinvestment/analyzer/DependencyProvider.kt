package com.yourinvestment.analyzer

import android.content.Context
import androidx.room.Room
import com.yourinvestment.analyzer.analysis.engine.GeminiAnalysisEngine
import com.yourinvestment.analyzer.data.service.MarketDataService
import com.yourinvestment.analyzer.data.service.RealTimeMarketDataService
import com.yourinvestment.analyzer.data.api.YouTubeApiService
import com.yourinvestment.analyzer.data.database.AppDatabase
import com.yourinvestment.analyzer.data.preferences.UserPreferencesRepository
import com.yourinvestment.analyzer.data.preferences.PromptSettingsRepository
import com.yourinvestment.analyzer.data.preferences.dataStore
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.data.repository.AnalysisRepositoryImpl
import com.yourinvestment.analyzer.domain.usecase.AnalyzeYouTubeVideoUseCase
import com.yourinvestment.analyzer.domain.usecase.ExtractAndAnalyzeStocksUseCase
import com.yourinvestment.analyzer.domain.usecase.ExportReportUseCase
import com.yourinvestment.analyzer.domain.usecase.GenerateDailyReportUseCase
import com.yourinvestment.analyzer.presentation.viewmodel.*
import com.yourinvestment.analyzer.util.ApiKeyProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Simple dependency provider to replace Hilt for manual dependency creation
 */
class DependencyProvider(private val context: Context) {

    init {
        // API 키 초기화
        ApiKeyProvider.initialize(context)
    }
    
    // Database
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }
    
    // DAOs
    private val dailyReportDao by lazy { database.dailyReportDao() }
    private val investmentSignalDao by lazy { database.investmentSignalDao() }
    private val youTubeChannelDao by lazy { database.youTubeChannelDao() }
    private val videoAnalysisDao by lazy { database.videoAnalysisDao() }
    private val portfolioDao by lazy { database.portfolioDao() }
    
    // Repository
    private val analysisRepository: AnalysisRepository by lazy {
        AnalysisRepositoryImpl(
            dailyReportDao,
            investmentSignalDao,
            youTubeChannelDao,
            videoAnalysisDao
        )
    }
    
    // API Services
    private val youTubeApiService by lazy {
        YouTubeApiService(ApiKeyProvider.YOUTUBE_API_KEY)
    }
    
    private val apiMarketDataService: MarketDataService by lazy {
        RealTimeMarketDataService()
    }
    
    private val serviceMarketDataService: MarketDataService by lazy {
        RealTimeMarketDataService()
    }
    
    // Preferences
    private val userPreferencesRepository by lazy {
        UserPreferencesRepository(context.dataStore)
    }
    
    private val promptSettingsRepository by lazy {
        PromptSettingsRepository(context)
    }
    
    // Analysis Engine
    val geminiAnalysisEngine by lazy {
        val engine = GeminiAnalysisEngine(ApiKeyProvider.GEMINI_API_KEY)
        // Initialize with saved system prompt if available
        runBlocking {
            try {
                val preferences = userPreferencesRepository.userPreferences.take(1).first()
                if (preferences.systemPrompt.isNotEmpty()) {
                    engine.updateSystemPrompt(preferences.systemPrompt)
                }
            } catch (e: Exception) {
                // If preferences aren't available yet, use default
            }
        }
        engine
    }
    
    // Use Cases
    private val generateDailyReportUseCase by lazy {
        GenerateDailyReportUseCase(analysisRepository)
    }
    
    private val extractAndAnalyzeStocksUseCase by lazy {
        ExtractAndAnalyzeStocksUseCase(
            geminiAnalysisEngine,
            analysisRepository
        )
    }
    
    private val analyzeYouTubeVideoUseCase by lazy {
        // API 키를 설정에서 가져오기
        val geminiApiKey = ApiKeyProvider.GEMINI_API_KEY

        AnalyzeYouTubeVideoUseCase(
            youTubeApiService,
            geminiAnalysisEngine,
            analysisRepository,
            extractAndAnalyzeStocksUseCase,
            context,
            geminiApiKey
        )
    }
    
    private val exportReportUseCase by lazy {
        ExportReportUseCase(context, analysisRepository)
    }
    
    // ViewModels
    fun createHomeViewModel(): HomeViewModel {
        return HomeViewModel(analysisRepository, generateDailyReportUseCase, serviceMarketDataService)
    }
    
    fun createAnalysisViewModel(): AnalysisViewModel {
        return AnalysisViewModel(analysisRepository, analyzeYouTubeVideoUseCase, youTubeApiService)
    }
    
    fun createDashboardViewModel(): DashboardViewModel {
        return DashboardViewModel(analysisRepository)
    }
    
    fun createChannelViewModel(): ChannelViewModel {
        return ChannelViewModel(analysisRepository, youTubeApiService)
    }
    
    fun createMarketViewModel(): MarketViewModel {
        return MarketViewModel(com.yourinvestment.analyzer.data.api.MarketDataService(), portfolioDao)
    }
    
    fun createPortfolioViewModel(): PortfolioViewModel {
        return PortfolioViewModel(portfolioDao, com.yourinvestment.analyzer.data.api.MarketDataService())
    }
    
    fun createSettingsViewModel(): SettingsViewModel {
        return SettingsViewModel(userPreferencesRepository, promptSettingsRepository, analysisRepository, geminiAnalysisEngine)
    }
    
    // Provide methods for Workers
    fun provideAnalysisRepository(): AnalysisRepository = analysisRepository
    fun provideYouTubeApiService(): YouTubeApiService = youTubeApiService
    fun provideAnalyzeYouTubeVideoUseCase(): AnalyzeYouTubeVideoUseCase = analyzeYouTubeVideoUseCase
    fun provideGenerateDailyReportUseCase(): GenerateDailyReportUseCase = generateDailyReportUseCase
    fun provideUserPreferencesRepository(): UserPreferencesRepository = userPreferencesRepository
}