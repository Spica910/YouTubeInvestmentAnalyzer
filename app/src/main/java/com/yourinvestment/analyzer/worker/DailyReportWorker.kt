package com.yourinvestment.analyzer.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.yourinvestment.analyzer.DependencyProvider
import com.yourinvestment.analyzer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyReportWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {
    
    private val dependencyProvider = DependencyProvider(applicationContext)
    private val generateDailyReportUseCase = dependencyProvider.provideGenerateDailyReportUseCase()
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val report = generateDailyReportUseCase()
            
            showNotification(
                title = "Daily Investment Report Ready",
                content = "Today's sentiment: ${report.overallSentiment}. Tap to view details."
            )
            
            return@withContext Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    
    private fun showNotification(title: String, content: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) 
            as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Reports",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily investment analysis reports"
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    companion object {
        const val WORK_NAME = "daily_report_work"
        private const val CHANNEL_ID = "daily_report_channel"
        private const val NOTIFICATION_ID = 1001
        
        fun createPeriodicWorkRequest(): PeriodicWorkRequest {
            val currentTime = Calendar.getInstance()
            val targetTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            
            if (currentTime.after(targetTime)) {
                targetTime.add(Calendar.DAY_OF_MONTH, 1)
            }
            
            val initialDelay = targetTime.timeInMillis - currentTime.timeInMillis
            
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            return PeriodicWorkRequestBuilder<DailyReportWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build()
        }
        
        fun createOneTimeWorkRequest(): OneTimeWorkRequest {
            return OneTimeWorkRequestBuilder<DailyReportWorker>()
                .build()
        }
    }
}