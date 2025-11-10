package com.yourinvestment.analyzer.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.yourinvestment.analyzer.data.database.converters.Converters
import com.yourinvestment.analyzer.data.database.dao.*
import com.yourinvestment.analyzer.data.database.entities.*

@Database(
    entities = [
        DailyReportEntity::class,
        InvestmentSignalEntity::class,
        YouTubeChannelEntity::class,
        VideoAnalysisEntity::class,
        PortfolioHoldingEntity::class,
        PortfolioTransactionEntity::class,
        WatchlistItemEntity::class,
        PortfolioPerformanceEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyReportDao(): DailyReportDao
    abstract fun investmentSignalDao(): InvestmentSignalDao
    abstract fun youTubeChannelDao(): YouTubeChannelDao
    abstract fun videoAnalysisDao(): VideoAnalysisDao
    abstract fun portfolioDao(): PortfolioDao
    
    companion object {
        const val DATABASE_NAME = "investment_analyzer_db"
    }
}