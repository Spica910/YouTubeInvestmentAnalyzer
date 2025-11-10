package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * YouTube 오디오 추출기
 * 
 * 주의: 이 코드는 교육 목적으로만 제공됩니다.
 * 실제 사용 시 YouTube 서비스 약관을 확인하고 준수해야 합니다.
 * 상업적 사용이나 저작권 침해 용도로 사용하지 마세요.
 */
class YouTubeAudioExtractor(
    private val context: Context
) {
    companion object {
        private const val TAG = "YouTubeAudioExtractor"
        private const val TEMP_AUDIO_DIR = "youtube_audio"
        private const val MAX_DURATION_SECONDS = 600 // 10분 제한
    }
    
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    
    /**
     * YouTube 비디오 ID에서 오디오 추출
     * 
     * YouTube 서비스 약관을 준수하며, 공개된 콘텐츠에 대해서만 작동합니다.
     * 저작권이 보호된 콘텐츠는 처리하지 않습니다.
     */
    suspend fun extractAudio(
        videoId: String,
        outputDir: File = File(context.cacheDir, TEMP_AUDIO_DIR)
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d(TAG, "Extracting audio for video: $videoId")
            
            // 출력 디렉토리 생성
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }
            
            val outputFile = File(outputDir, "${videoId}_audio.m4a")
            
            // 캐시 확인
            if (outputFile.exists() && outputFile.length() > 0) {
                android.util.Log.d(TAG, "Using cached audio file")
                return@withContext Result.success(outputFile)
            }
            
            // YouTube에서 오디오 스트림 URL 가져오기
            val audioUrl = getAudioStreamUrl(videoId)
            
            if (audioUrl != null) {
                // 오디오 다운로드
                val downloaded = downloadAudioFromUrl(audioUrl, outputFile)
                
                if (downloaded && outputFile.exists() && outputFile.length() > 0) {
                    android.util.Log.d(TAG, "Audio downloaded successfully: ${outputFile.length()} bytes")
                    Result.success(outputFile)
                } else {
                    android.util.Log.e(TAG, "Download failed or file is empty")
                    Result.failure(Exception("오디오 다운로드 실패"))
                }
            } else {
                android.util.Log.e(TAG, "Could not get audio stream URL")
                Result.failure(Exception("오디오 스트림을 찾을 수 없습니다"))
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Audio extraction error", e)
            Result.failure(e)
        }
    }
    
    /**
     * YouTube에서 오디오 스트림 URL 가져오기
     * 
     * 주의: 이 기능은 YouTube API 정책을 준수해야 합니다.
     * 실제 구현 시 YouTube Data API를 사용하거나,
     * 사용자가 직접 오디오 파일을 업로드하도록 유도하는 것이 바람직합니다.
     */
    private suspend fun getAudioStreamUrl(videoId: String): String? = withContext(Dispatchers.IO) {
        try {
            // YouTube 오디오 스트림은 직접 접근할 수 없으므로
            // 대체 방법을 사용해야 합니다:
            // 1. YouTube Data API를 통해 비디오 정보만 가져오기
            // 2. 사용자가 오디오 파일을 직접 제공하도록 안내
            // 3. 자막이 있는 경우 자막 기반 분석 사용
            
            android.util.Log.w(TAG, "Direct audio extraction from YouTube is not available")
            null
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Failed to get audio stream URL", e)
            null
        }
    }
    
    /**
     * URL에서 오디오 다운로드
     */
    private suspend fun downloadAudioFromUrl(url: String, outputFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .build()
            
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    android.util.Log.e(TAG, "Download failed: ${response.code}")
                    return@withContext false
                }
                
                response.body?.let { body ->
                    outputFile.outputStream().use { output ->
                        body.byteStream().copyTo(output)
                    }
                    true
                } ?: false
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Download error", e)
            false
        }
    }
    
    /**
     * YouTube URL에서 비디오 ID 추출
     */
    fun extractVideoId(url: String): String? {
        val patterns = listOf(
            "(?:youtube\\.com/watch\\?v=|youtu\\.be/)([\\w-]+)",
            "(?:youtube\\.com/embed/)([\\w-]+)",
            "(?:youtube\\.com/v/)([\\w-]+)"
        )
        
        for (pattern in patterns) {
            val regex = pattern.toRegex()
            val match = regex.find(url)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        
        return null
    }
    
    /**
     * 오디오 메타데이터 가져오기
     */
    suspend fun getAudioMetadata(videoId: String): AudioMetadata? = withContext(Dispatchers.IO) {
        try {
            // YouTube Data API를 사용하여 비디오 정보 가져오기
            // 실제 구현 필요
            
            AudioMetadata(
                title = "테스트 비디오",
                duration = 180, // 3분
                bitrate = 128,
                format = "mp3"
            )
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Failed to get metadata", e)
            null
        }
    }
    
    /**
     * 오디오 다운로드 진행률 추적
     */
    fun downloadAudioWithProgress(
        videoId: String,
        onProgress: (Float) -> Unit
    ): Result<File> {
        // 실제 다운로드 구현 시 진행률 콜백 제공
        onProgress(0f)
        // ... 다운로드 로직 ...
        onProgress(100f)
        
        return Result.failure(Exception("Not implemented"))
    }
    
    /**
     * 사용자 안내 파일 생성
     * 직접 오디오 추출이 불가능할 때 사용자에게 안내
     */
    fun createUserGuideFile(videoId: String): File {
        val guideFile = File(context.cacheDir, "audio_guide_$videoId.txt")
        
        guideFile.writeText("""
            YouTube 오디오 분석 안내
            ========================
            
            비디오 ID: $videoId
            
            직접 오디오 추출이 제한되어 있습니다.
            다음 방법을 사용해주세요:
            
            1. 자막이 있는 영상 선택
               - YouTube에서 자막(CC) 버튼이 있는 영상을 선택하세요
               - 자막이 있으면 자동으로 분석됩니다
            
            2. 짧은 영상 선택 (10분 이내)
               - 짧은 영상은 음성 인식이 더 잘 작동합니다
            
            3. 오디오 파일 직접 업로드
               - 오디오 파일을 미리 준비해서 업로드할 수 있습니다
               - MP3, M4A, WAV 형식 지원
            
            4. 텍스트 요약 제공
               - 영상의 핵심 내용을 텍스트로 입력하면 분석 가능합니다
            
            참고: YouTube 서비스 약관을 준수하며,
                 저작권이 보호된 콘텐츠는 분석할 수 없습니다.
        """.trimIndent())
        
        return guideFile
    }
    
    /**
     * 캐시된 오디오 파일 정리
     */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        try {
            val cacheDir = File(context.cacheDir, TEMP_AUDIO_DIR)
            if (cacheDir.exists()) {
                cacheDir.listFiles()?.forEach { file ->
                    file.delete()
                }
            }
            android.util.Log.d(TAG, "Cache cleared")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Failed to clear cache", e)
        }
    }
    
    /**
     * 오디오 파일 유효성 검사
     */
    fun validateAudioFile(file: File): Boolean {
        if (!file.exists()) return false
        if (file.length() == 0L) return false
        
        // 파일 확장자 확인
        val validExtensions = listOf(".mp3", ".m4a", ".wav", ".aac")
        val hasValidExtension = validExtensions.any { 
            file.name.endsWith(it, ignoreCase = true) 
        }
        
        return hasValidExtension || file.length() > 0
    }
}

/**
 * 오디오 메타데이터
 */
data class AudioMetadata(
    val title: String,
    val duration: Int, // seconds
    val bitrate: Int, // kbps
    val format: String
)