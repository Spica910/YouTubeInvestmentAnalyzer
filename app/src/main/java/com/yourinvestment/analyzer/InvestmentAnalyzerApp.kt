package com.yourinvestment.analyzer

import android.app.Application
import androidx.work.*
import com.yourinvestment.analyzer.worker.ChannelSyncWorker
import com.yourinvestment.analyzer.worker.DailyReportWorker

/**
 * Application class for Investment Analyzer
 */
class InvestmentAnalyzerApp : Application(), Configuration.Provider {
    
    lateinit var dependencyProvider: DependencyProvider
        private set
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize any app-wide configurations here
        initializeApp()
        scheduleBackgroundWork()
    }
    
    private fun initializeApp() {
        // Initialize dependency provider
        dependencyProvider = DependencyProvider(this)
        
        // Initialize crash reporting, analytics, etc.
    }
    
    private fun scheduleBackgroundWork() {
        val workManager = WorkManager.getInstance(this)
        
        // Schedule daily report generation
        workManager.enqueueUniquePeriodicWork(
            DailyReportWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            DailyReportWorker.createPeriodicWorkRequest()
        )
        
        // Schedule channel sync
        workManager.enqueueUniquePeriodicWork(
            ChannelSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            ChannelSyncWorker.createPeriodicWorkRequest()
        )
    }
    
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .build()
}