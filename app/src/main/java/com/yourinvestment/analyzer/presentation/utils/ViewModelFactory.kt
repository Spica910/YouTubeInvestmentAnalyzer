package com.yourinvestment.analyzer.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yourinvestment.analyzer.InvestmentAnalyzerApp
import com.yourinvestment.analyzer.presentation.viewmodel.*

/**
 * Factory functions to create ViewModels with manual dependency injection
 */

@Composable
fun homeViewModel(): HomeViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createHomeViewModel() }
}

@Composable
fun analysisViewModel(): AnalysisViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createAnalysisViewModel() }
}

@Composable
fun dashboardViewModel(): DashboardViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createDashboardViewModel() }
}

@Composable
fun channelViewModel(): ChannelViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createChannelViewModel() }
}

@Composable
fun marketViewModel(): MarketViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createMarketViewModel() }
}

@Composable
fun portfolioViewModel(): PortfolioViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createPortfolioViewModel() }
}

@Composable
fun settingsViewModel(): SettingsViewModel {
    val context = LocalContext.current
    val app = context.applicationContext as InvestmentAnalyzerApp
    return viewModel { app.dependencyProvider.createSettingsViewModel() }
}