package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * OpenAI Whisper API를 사용한 Speech-to-Text 서비스
 * 
 * 참고: OpenAI API 키가 필요합니다.
 * 무료 대안: AssemblyAI, Rev.ai (무료 티어 있음)
 */
class WhisperSTTService(
    private val context: Context,
    private val apiKey: String? = null
) {
    companion object {
        private const val TAG = "WhisperSTT"
        private const val OPENAI_API_URL = "https://api.openai.com/v1/audio/transcriptions"
        private const val ASSEMBLYAI_API_URL = "https://api.assemblyai.com/v2"
        private const val MAX_FILE_SIZE = 25 * 1024 * 1024 // 25MB (Whisper 제한)
    }
    
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    
    /**
     * Whisper API를 사용한 오디오 전사
     */
    suspend fun transcribeWithWhisper(
        audioFile: File,
        language: String = "ko"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (apiKey.isNullOrEmpty()) {
                android.util.Log.e(TAG, "OpenAI API key not provided")
                return@withContext Result.failure(Exception("OpenAI API 키가 설정되지 않았습니다"))
            }
            
            if (audioFile.length() > MAX_FILE_SIZE) {
                android.util.Log.e(TAG, "File too large: ${audioFile.length()} bytes")
                return@withContext Result.failure(Exception("파일 크기가 너무 큽니다 (최대 25MB)"))
            }
            
            android.util.Log.d(TAG, "Starting Whisper transcription for: ${audioFile.name}")
            
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/*".toMediaType())
                )
                .addFormDataPart("model", "whisper-1")
                .addFormDataPart("language", language)
                .addFormDataPart("response_format", "json")
                .build()
            
            val request = Request.Builder()
                .url(OPENAI_API_URL)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()
            
            httpClient.newCall(request).execute().use { response ->
                val responseBody = response.body?.string() ?: ""
                
                if (!response.isSuccessful) {
                    android.util.Log.e(TAG, "Whisper API error: ${response.code} - $responseBody")
                    return@withContext Result.failure(
                        Exception("Whisper API 오류: ${response.code}")
                    )
                }
                
                val json = JSONObject(responseBody)
                val transcription = json.getString("text")
                
                android.util.Log.d(TAG, "Transcription successful: ${transcription.length} chars")
                Result.success(transcription)
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Whisper transcription failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * AssemblyAI를 사용한 오디오 전사 (무료 티어 있음)
     */
    suspend fun transcribeWithAssemblyAI(
        audioFile: File,
        apiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d(TAG, "Starting AssemblyAI transcription")
            
            // 1. 파일 업로드
            val uploadUrl = uploadToAssemblyAI(audioFile, apiKey)
            if (uploadUrl == null) {
                return@withContext Result.failure(Exception("파일 업로드 실패"))
            }
            
            // 2. 전사 요청
            val transcriptId = requestTranscription(uploadUrl, apiKey)
            if (transcriptId == null) {
                return@withContext Result.failure(Exception("전사 요청 실패"))
            }
            
            // 3. 결과 대기 및 가져오기
            val transcription = pollTranscriptionResult(transcriptId, apiKey)
            
            if (transcription != null) {
                android.util.Log.d(TAG, "AssemblyAI transcription successful")
                Result.success(transcription)
            } else {
                Result.failure(Exception("전사 결과를 가져올 수 없습니다"))
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "AssemblyAI transcription failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * AssemblyAI에 파일 업로드
     */
    private suspend fun uploadToAssemblyAI(file: File, apiKey: String): String? = 
        withContext(Dispatchers.IO) {
            try {
                val requestBody = file.asRequestBody("audio/*".toMediaType())
                
                val request = Request.Builder()
                    .url("$ASSEMBLYAI_API_URL/upload")
                    .addHeader("Authorization", apiKey)
                    .post(requestBody)
                    .build()
                
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        android.util.Log.e(TAG, "Upload failed: ${response.code}")
                        return@withContext null
                    }
                    
                    val json = JSONObject(response.body?.string() ?: "{}")
                    json.getString("upload_url")
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Upload error", e)
                null
            }
        }
    
    /**
     * AssemblyAI 전사 요청
     */
    private suspend fun requestTranscription(audioUrl: String, apiKey: String): String? = 
        withContext(Dispatchers.IO) {
            try {
                val json = JSONObject().apply {
                    put("audio_url", audioUrl)
                    put("language_code", "ko")
                }
                
                val requestBody = RequestBody.create(
                    "application/json".toMediaType(),
                    json.toString()
                )
                
                val request = Request.Builder()
                    .url("$ASSEMBLYAI_API_URL/transcript")
                    .addHeader("Authorization", apiKey)
                    .post(requestBody)
                    .build()
                
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        android.util.Log.e(TAG, "Transcription request failed: ${response.code}")
                        return@withContext null
                    }
                    
                    val responseJson = JSONObject(response.body?.string() ?: "{}")
                    responseJson.getString("id")
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Transcription request error", e)
                null
            }
        }
    
    /**
     * AssemblyAI 전사 결과 폴링
     */
    private suspend fun pollTranscriptionResult(
        transcriptId: String,
        apiKey: String,
        maxAttempts: Int = 60,
        delaySeconds: Long = 5
    ): String? = withContext(Dispatchers.IO) {
        repeat(maxAttempts) { attempt ->
            try {
                val request = Request.Builder()
                    .url("$ASSEMBLYAI_API_URL/transcript/$transcriptId")
                    .addHeader("Authorization", apiKey)
                    .get()
                    .build()
                
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        android.util.Log.e(TAG, "Poll failed: ${response.code}")
                        return@withContext null
                    }
                    
                    val json = JSONObject(response.body?.string() ?: "{}")
                    val status = json.getString("status")
                    
                    android.util.Log.d(TAG, "Transcription status: $status (attempt ${attempt + 1})")
                    
                    when (status) {
                        "completed" -> {
                            return@withContext json.getString("text")
                        }
                        "error" -> {
                            val error = json.optString("error", "Unknown error")
                            android.util.Log.e(TAG, "Transcription error: $error")
                            return@withContext null
                        }
                        "processing", "queued" -> {
                            // 계속 대기
                            kotlinx.coroutines.delay(delaySeconds * 1000)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Poll error", e)
            }
        }
        
        android.util.Log.e(TAG, "Transcription timeout")
        null
    }
    
    /**
     * 로컬 Whisper 모델 사용 (Whisper.cpp Android 바인딩)
     * 오프라인에서 작동하지만 성능이 제한적일 수 있음
     */
    suspend fun transcribeWithLocalWhisper(
        audioFile: File,
        modelPath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d(TAG, "Local Whisper transcription not yet implemented")
            
            // Whisper.cpp Android 바인딩 구현 필요
            // https://github.com/ggerganov/whisper.cpp 참조
            
            Result.failure(Exception("로컬 Whisper 모델은 아직 구현되지 않았습니다"))
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Local Whisper failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * 여러 STT 서비스를 순차적으로 시도
     */
    suspend fun transcribeWithFallback(
        audioFile: File,
        openAiKey: String? = null,
        assemblyAiKey: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        // 1. OpenAI Whisper 시도
        if (!openAiKey.isNullOrEmpty()) {
            val whisperResult = transcribeWithWhisper(audioFile)
            if (whisperResult.isSuccess) {
                return@withContext whisperResult
            }
        }
        
        // 2. AssemblyAI 시도
        if (!assemblyAiKey.isNullOrEmpty()) {
            val assemblyResult = transcribeWithAssemblyAI(audioFile, assemblyAiKey)
            if (assemblyResult.isSuccess) {
                return@withContext assemblyResult
            }
        }
        
        // 3. Android 내장 음성 인식 시도
        val androidSTT = AndroidSpeechRecognitionService(context)
        val androidResult = androidSTT.transcribeAudioFile(audioFile)
        if (androidResult.isSuccess) {
            return@withContext Result.success(androidResult.getOrNull() ?: "")
        }
        
        // 모든 방법 실패
        Result.failure(Exception("모든 STT 서비스가 실패했습니다"))
    }
}