package com.yourinvestment.analyzer.worker

import android.content.Context
import androidx.work.*
import com.yourinvestment.analyzer.DependencyProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ChannelSyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {
    
    private val dependencyProvider = DependencyProvider(applicationContext)
    private val repository = dependencyProvider.provideAnalysisRepository()
    private val youTubeApiService = dependencyProvider.provideYouTubeApiService()
    private val analyzeVideoUseCase = dependencyProvider.provideAnalyzeYouTubeVideoUseCase()
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val trackedChannels = repository.getTrackedChannels().first()
            
            if (trackedChannels.isEmpty()) {
                return@withContext Result.success()
            }
            
            var videosAnalyzed = 0
            val maxVideosPerChannel = 5
            
            trackedChannels.forEach { channel ->
                if (isStopped) return@withContext Result.success()
                
                try {
                    val videos = youTubeApiService.getChannelVideos(
                        channelId = channel.channelId,
                        maxResults = maxVideosPerChannel.toLong()
                    )
                    
                    videos.forEach { video ->
                        if (isStopped) return@withContext Result.success()
                        
                        try {
                            val existingAnalysis = repository.getVideoAnalysesByChannel(channel.channelId)
                                .first()
                                .find { it.videoId == video.videoId }
                            
                            if (existingAnalysis == null) {
                                analyzeVideoUseCase(video.videoId)
                                videosAnalyzed++
                                
                                setProgress(
                                    workDataOf(
                                        KEY_PROGRESS to videosAnalyzed,
                                        KEY_CHANNEL_NAME to channel.channelName
                                    )
                                )
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    
                    val channelDetails = youTubeApiService.getChannelDetails(channel.channelId)
                    channelDetails?.let {
                        repository.updateChannelCredibility(
                            channel.channelId,
                            calculateCredibilityScore(it.subscriberCount, it.videoCount)
                        )
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            return@withContext Result.success(
                workDataOf(
                    KEY_VIDEOS_ANALYZED to videosAnalyzed
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
    
    private fun calculateCredibilityScore(subscriberCount: Long, videoCount: Long): Double {
        val subscriberScore = when {
            subscriberCount >= 1_000_000 -> 0.9
            subscriberCount >= 100_000 -> 0.7
            subscriberCount >= 10_000 -> 0.5
            subscriberCount >= 1_000 -> 0.3
            else -> 0.1
        }
        
        val videoScore = when {
            videoCount >= 500 -> 0.9
            videoCount >= 100 -> 0.7
            videoCount >= 50 -> 0.5
            videoCount >= 10 -> 0.3
            else -> 0.1
        }
        
        return (subscriberScore * 0.7 + videoScore * 0.3)
    }
    
    companion object {
        const val WORK_NAME = "channel_sync_work"
        const val KEY_PROGRESS = "progress"
        const val KEY_CHANNEL_NAME = "channel_name"
        const val KEY_VIDEOS_ANALYZED = "videos_analyzed"
        
        fun createPeriodicWorkRequest(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            
            return PeriodicWorkRequestBuilder<ChannelSyncWorker>(
                repeatInterval = 6,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
        }
        
        fun createOneTimeWorkRequest(): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            return OneTimeWorkRequestBuilder<ChannelSyncWorker>()
                .setConstraints(constraints)
                .build()
        }
    }
}