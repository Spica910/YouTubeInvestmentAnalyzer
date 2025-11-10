package com.yourinvestment.analyzer.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.yourinvestment.analyzer.data.database.entities.DailyReportEntity
import com.yourinvestment.analyzer.data.database.entities.InvestmentSignalEntity
import com.yourinvestment.analyzer.data.repository.AnalysisRepository
import com.yourinvestment.analyzer.domain.usecase.GenerateDailyReportUseCase
import com.yourinvestment.analyzer.presentation.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever
import java.time.LocalDate

/**
 * Test for HomeViewModel
 */
@ExperimentalCoroutinesApi
class HomeViewModelTest {
    
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()
    
    private val testDispatcher = StandardTestDispatcher()
    
    @Mock
    private lateinit var analysisRepository: AnalysisRepository
    
    @Mock
    private lateinit var generateDailyReportUseCase: GenerateDailyReportUseCase
    
    @Mock
    private lateinit var marketDataService: com.yourinvestment.analyzer.data.service.MarketDataService
    
    private lateinit var viewModel: HomeViewModel
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        Dispatchers.setMain(testDispatcher)
    }
    
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    @Test
    fun `init should load daily report and signals`() = runTest {
        // Given
        val mockReport = DailyReportEntity(
            id = 1,
            date = LocalDate.now(),
            summary = "Test summary",
            overallSentiment = "POSITIVE",
            keyInsights = "Test insights",
            recommendations = "Test recommendations",
            createdAt = System.currentTimeMillis()
        )
        
        val mockSignals = listOf(
            InvestmentSignalEntity(
                id = 1,
                assetSymbol = "AAPL",
                assetType = "STOCK",
                signalType = "BUY",
                confidence = 0.8,
                reasoning = "Test reasoning",
                targetPrice = 150.0,
                stopLoss = 140.0,
                technicalScore = 0.7,
                fundamentalScore = 0.8,
                sentimentScore = 0.75,
                riskLevel = "MEDIUM",
                timeHorizon = "SHORT",
                createdAt = System.currentTimeMillis()
            )
        )
        
        whenever(analysisRepository.getTodayReport()).thenReturn(flowOf(mockReport))
        whenever(analysisRepository.getLatestInvestmentSignals(5)).thenReturn(flowOf(mockSignals))
        
        // When
        viewModel = HomeViewModel(analysisRepository, generateDailyReportUseCase, marketDataService)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(mockReport, viewModel.dailyReport.value)
        assertEquals(mockSignals, viewModel.latestSignals.value)
        assertFalse(viewModel.isGeneratingReport.value)
    }
    
    @Test
    fun `generateDailyReport should update state correctly`() = runTest {
        // Given
        val mockReport = DailyReportEntity(
            id = 2,
            date = LocalDate.now(),
            summary = "Generated summary",
            overallSentiment = "NEUTRAL",
            keyInsights = "Generated insights",
            recommendations = "Generated recommendations",
            createdAt = System.currentTimeMillis()
        )
        
        whenever(analysisRepository.getTodayReport()).thenReturn(flowOf(null))
        whenever(analysisRepository.getLatestInvestmentSignals(5)).thenReturn(flowOf(emptyList()))
        whenever(generateDailyReportUseCase.invoke()).thenReturn(mockReport)
        
        viewModel = HomeViewModel(analysisRepository, generateDailyReportUseCase, marketDataService)
        
        // When
        viewModel.generateDailyReport()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(mockReport, viewModel.dailyReport.value)
        assertFalse(viewModel.isGeneratingReport.value)
    }
    
    @Test
    fun `refreshData should reload report and signals`() = runTest {
        // Given
        whenever(analysisRepository.getTodayReport()).thenReturn(flowOf(null))
        whenever(analysisRepository.getLatestInvestmentSignals(5)).thenReturn(flowOf(emptyList()))
        
        viewModel = HomeViewModel(analysisRepository, generateDailyReportUseCase, marketDataService)
        
        val newReport = DailyReportEntity(
            id = 3,
            date = LocalDate.now(),
            summary = "Refreshed summary",
            overallSentiment = "POSITIVE",
            keyInsights = "Refreshed insights",
            recommendations = "Refreshed recommendations",
            createdAt = System.currentTimeMillis()
        )
        
        whenever(analysisRepository.getTodayReport()).thenReturn(flowOf(newReport))
        
        // When
        viewModel.refreshData()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(newReport, viewModel.dailyReport.value)
    }
}