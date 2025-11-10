package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

class AudioExtractionService(private val context: Context) {
    
    companion object {
        const val BUFFER_SIZE = 1024 * 1024 // 1MB buffer
        const val AUDIO_MIME_TYPE = "audio/"
    }
    
    /**
     * YouTube URL에서 오디오를 추출합니다.
     * YouTube-dl 또는 yt-dlp를 사용하여 오디오 스트림을 다운로드합니다.
     */
    suspend fun extractAudioFromYouTube(
        videoUrl: String,
        outputPath: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("AudioExtraction", "Extracting audio from: $videoUrl")
            
            // YouTube 영상에서 오디오만 추출
            val outputFile = File(outputPath)
            
            // yt-dlp를 사용한 오디오 추출 (Python 스크립트 호출 필요)
            // 실제 구현에서는 YouTube API 또는 외부 라이브러리 사용
            val success = downloadAudioStream(videoUrl, outputFile)
            
            if (success) {
                android.util.Log.d("AudioExtraction", "Audio extracted successfully to: ${outputFile.absolutePath}")
                Result.success(outputFile)
            } else {
                android.util.Log.e("AudioExtraction", "Failed to extract audio")
                Result.failure(Exception("오디오 추출 실패 - YouTube 오디오 다운로드는 추가 설정이 필요합니다"))
            }
        } catch (e: Exception) {
            android.util.Log.e("AudioExtraction", "Audio extraction error", e)
            Result.failure(e)
        }
    }
    
    /**
     * 비디오 파일에서 오디오 트랙을 추출합니다.
     */
    suspend fun extractAudioFromVideo(
        videoPath: String,
        outputPath: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val extractor = MediaExtractor()
            extractor.setDataSource(videoPath)
            
            // 오디오 트랙 찾기
            val audioTrackIndex = findAudioTrack(extractor)
            if (audioTrackIndex < 0) {
                return@withContext Result.failure(Exception("오디오 트랙을 찾을 수 없습니다"))
            }
            
            extractor.selectTrack(audioTrackIndex)
            val audioFormat = extractor.getTrackFormat(audioTrackIndex)
            
            // 출력 파일 설정
            val outputFile = File(outputPath)
            val muxer = MediaMuxer(
                outputFile.absolutePath,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            val outputAudioTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()
            
            // 오디오 데이터 추출 및 저장
            val buffer = ByteBuffer.allocate(BUFFER_SIZE)
            val bufferInfo = android.media.MediaCodec.BufferInfo()
            
            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                
                bufferInfo.apply {
                    offset = 0
                    size = sampleSize
                    presentationTimeUs = extractor.sampleTime
                    flags = extractor.sampleFlags
                }
                
                muxer.writeSampleData(outputAudioTrackIndex, buffer, bufferInfo)
                extractor.advance()
            }
            
            // 정리
            muxer.stop()
            muxer.release()
            extractor.release()
            
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 오디오 파일을 WAV 포맷으로 변환합니다.
     * Speech-to-Text API에서 더 나은 인식률을 위해 사용합니다.
     */
    suspend fun convertToWav(
        inputPath: String,
        outputPath: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            // FFmpeg 또는 Android의 MediaCodec을 사용한 변환
            // 실제 구현 필요
            val outputFile = File(outputPath)
            
            // 변환 로직 구현
            val success = performWavConversion(inputPath, outputFile)
            
            if (success) {
                Result.success(outputFile)
            } else {
                Result.failure(Exception("WAV 변환 실패"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 오디오 파일을 청크로 분할합니다.
     * 긴 오디오 파일의 경우 API 제한을 피하기 위해 사용합니다.
     */
    suspend fun splitAudioIntoChunks(
        audioPath: String,
        chunkDurationSeconds: Int = 60
    ): Result<List<File>> = withContext(Dispatchers.IO) {
        try {
            val chunks = mutableListOf<File>()
            val audioFile = File(audioPath)
            
            // 오디오 파일을 지정된 길이로 분할
            // 실제 구현 필요
            val chunkFiles = performAudioSplitting(audioFile, chunkDurationSeconds)
            
            Result.success(chunkFiles)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun findAudioTrack(extractor: MediaExtractor): Int {
        val trackCount = extractor.trackCount
        for (i in 0 until trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(AUDIO_MIME_TYPE)) {
                return i
            }
        }
        return -1
    }
    
    private suspend fun downloadAudioStream(
        videoUrl: String,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        android.util.Log.d("AudioExtraction", "Attempting to download audio stream")
        
        try {
            // YouTubeAudioExtractor 사용
            val extractor = YouTubeAudioExtractor(context)
            
            // URL에서 비디오 ID 추출
            val videoId = extractor.extractVideoId(videoUrl)
            if (videoId == null) {
                android.util.Log.e("AudioExtraction", "Invalid YouTube URL: $videoUrl")
                return@withContext false
            }
            
            android.util.Log.d("AudioExtraction", "Extracted video ID: $videoId")
            
            // 오디오 추출
            val result = extractor.extractAudio(videoId)
            
            if (result.isSuccess) {
                val extractedFile = result.getOrNull()!!
                
                // 추출된 파일을 목표 위치로 이동
                if (extractedFile.absolutePath != outputFile.absolutePath) {
                    extractedFile.copyTo(outputFile, overwrite = true)
                    extractedFile.delete()
                }
                
                android.util.Log.d("AudioExtraction", "Audio extracted successfully to: ${outputFile.absolutePath}")
                return@withContext true
            } else {
                android.util.Log.e("AudioExtraction", "Audio extraction failed: ${result.exceptionOrNull()?.message}")
                return@withContext false
            }
        } catch (e: Exception) {
            android.util.Log.e("AudioExtraction", "Failed to extract audio", e)
            
            // 사용자에게 대체 방법 안내
            android.util.Log.e("AudioExtraction", "Cannot extract audio directly from YouTube")
            return@withContext false
        }
    }
    
    private suspend fun performWavConversion(
        inputPath: String,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        // WAV 변환 로직 구현
        // MediaCodec 또는 FFmpeg 사용
        true // 임시 반환값
    }
    
    private suspend fun performAudioSplitting(
        audioFile: File,
        chunkDurationSeconds: Int
    ): List<File> = withContext(Dispatchers.IO) {
        android.util.Log.d("AudioExtraction", "Splitting audio into ${chunkDurationSeconds}s chunks")
        
        // 오디오 분할 로직 구현
        // 실제로는 MediaExtractor와 MediaMuxer를 사용하여 구현
        
        // 임시로 단일 파일 반환
        if (audioFile.exists()) {
            android.util.Log.w("AudioExtraction", "Audio splitting not implemented, returning original file")
            listOf(audioFile)
        } else {
            android.util.Log.e("AudioExtraction", "Audio file does not exist")
            emptyList()
        }
    }
}