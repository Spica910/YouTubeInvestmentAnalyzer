package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SpeechToTextService(
    private val context: Context,
    private val geminiApiKey: String
) {
    
    // OkHttp client for external APIs
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    companion object {
        const val LANGUAGE_CODE = "ko-KR" // 한국어 설정
        const val MAX_AUDIO_LENGTH_MS = 60000 // 최대 60초
    }
    
    private val geminiModel by lazy {
        GenerativeModel(
            modelName = "gemini-1.5-flash-latest",
            apiKey = geminiApiKey,
            generationConfig = generationConfig {
                temperature = 0.3f // 전사 작업이므로 낮은 temperature
                maxOutputTokens = 4096
            }
        )
    }
    
    /**
     * Gemini 1.5 Flash를 사용하여 오디오 파일을 직접 전사합니다.
     */
    private suspend fun transcribeAudioWithGemini(audioFile: File): Result<TranscriptionResult> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("SpeechToText", "Starting direct Gemini transcription for file: ${audioFile.name}")

            val prompt = "다음 오디오를 한국어로 전사해주세요. 투자 및 금융 관련 용어에 주의하여 정확하게 작성해주세요."
            val audioData = audioFile.readBytes()

            val content = content {
                text(prompt)
                blob("audio/mpeg", audioData) // MIME 타입은 실제 파일 형식에 맞게 조정 필요
            }

            val response = geminiModel.generateContent(content)
            val transcript = response.text ?: ""

            if (transcript.isBlank()) {
                android.util.Log.w("SpeechToText", "Gemini transcription returned empty text.")
                Result.failure(Exception("Gemini 전사에 실패했습니다. 응답이 비어있습니다."))
            } else {
                android.util.Log.d("SpeechToText", "Gemini transcription successful, length: ${transcript.length}")
                Result.success(
                    TranscriptionResult(
                        fullText = transcript,
                        segments = parseTranscriptionSegments(transcript), // 간단한 파싱
                        language = LANGUAGE_CODE,
                        confidence = 0.9
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("SpeechToText", "Direct Gemini transcription failed", e)
            Result.failure(e)
        }
    }

    /**
     * 여러 방법을 사용한 오디오 전사
     * 1. Whisper API 시도 (OpenAI 또는 AssemblyAI)
     * 2. Android 내장 음성 인식 시도
     * 3. Gemini로 텍스트 정제
     */
    suspend fun transcribeWithGemini(
        audioFile: File,
        language: String = LANGUAGE_CODE,
        openAiKey: String? = null,
        assemblyAiKey: String? = null
    ): Result<TranscriptionResult> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("SpeechToText", "Starting transcription for file: ${audioFile.name}, size: ${audioFile.length()}")

            // 1. Gemini 1.5 직접 전사 시도
            val geminiResult = transcribeAudioWithGemini(audioFile)
            if (geminiResult.isSuccess) {
                android.util.Log.d("SpeechToText", "Direct Gemini transcription successful.")
                return@withContext geminiResult
            }

            android.util.Log.w("SpeechToText", "Direct Gemini transcription failed. Falling back to other methods.")
            
            // 파일 크기 체크 (Fallback용)
            if (audioFile.length() > 25 * 1024 * 1024) { // 25MB 제한 (Whisper 기준)
                android.util.Log.e("SpeechToText", "Audio file too large for fallback: ${audioFile.length()} bytes")
                return@withContext Result.failure(Exception("오디오 파일이 너무 큽니다 (최대 25MB)"))
            }
            
            var transcriptionText: String? = null
            
            // 2. Whisper API 시도 (Fallback)
            if (!openAiKey.isNullOrEmpty() || !assemblyAiKey.isNullOrEmpty()) {
                val whisperService = WhisperSTTService(context, openAiKey)
                val whisperResult = whisperService.transcribeWithFallback(
                    audioFile = audioFile,
                    openAiKey = openAiKey,
                    assemblyAiKey = assemblyAiKey
                )
                
                if (whisperResult.isSuccess) {
                    transcriptionText = whisperResult.getOrNull()
                    android.util.Log.d("SpeechToText", "Whisper STT successful: ${transcriptionText?.length} characters")
                } else {
                    android.util.Log.w("SpeechToText", "Whisper STT failed, trying Android STT")
                }
            }
            
            // 3. Whisper 실패 시 Android 내장 음성 인식 사용 (Fallback)
            if (transcriptionText.isNullOrEmpty()) {
                val androidSTT = AndroidSpeechRecognitionService(context)
                val androidResult = androidSTT.transcribeAudioFile(audioFile, language)
                
                if (androidResult.isSuccess) {
                    transcriptionText = androidResult.getOrNull()
                    android.util.Log.d("SpeechToText", "Android STT successful: ${transcriptionText?.length} characters")
                } else {
                    android.util.Log.w("SpeechToText", "Android STT also failed")
                }
            }
            
            // 4. Fallback 전사 결과 처리
            if (!transcriptionText.isNullOrEmpty()) {
                // Gemini를 사용하여 전사 결과 정제 및 구조화
                val refinedResult = refineTranscriptionWithGemini(transcriptionText)
                
                if (refinedResult.isSuccess) {
                    Result.success(refinedResult.getOrNull()!!)
                } else {
                    // 정제 실패 시 원본 텍스트 사용
                    Result.success(
                        TranscriptionResult(
                            fullText = transcriptionText,
                            segments = parseTranscriptionSegments(transcriptionText),
                            language = language,
                            confidence = 0.75
                        )
                    )
                }
            } else {
                // 모든 방법 실패
                android.util.Log.e("SpeechToText", "All transcription methods failed")
                Result.failure(Exception("음성 인식에 실패했습니다. 자막이 있는 영상을 선택하거나 짧은 영상으로 시도해주세요."))
            }
        } catch (e: Exception) {
            android.util.Log.e("SpeechToText", "Transcription failed", e)
            Result.failure(e)
        }
    }
    
    /**
     * 대체 전사 방법 - 설정에서 API 키 확인
     */
    private suspend fun tryAlternativeTranscription(
        audioFile: File,
        language: String
    ): Result<TranscriptionResult> {
        android.util.Log.w("SpeechToText", "Alternative transcription attempted")
        
        // 설정에서 API 키 가져오기 시도
        // 이 부분은 PromptSettingsRepository에서 처리해야 함
        
        return Result.success(
            TranscriptionResult(
                fullText = "[음성 인식 사용 불가]\n\n해결 방법:\n1. 설정에서 OpenAI 또는 AssemblyAI API 키 입력\n2. 자막이 있는 영상 선택\n3. 짧은 영상(10분 이내) 선택\n4. 기기의 Google 음성 인식 설정 확인",
                segments = emptyList(),
                language = language,
                confidence = 0.0
            )
        )
    }
    
    /**
     * OpenAI Whisper API를 사용한 전사 (또는 대체 무료 API)
     */
    private suspend fun transcribeWithWhisperAPI(audioFile: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            // 실제로는 Whisper API나 다른 STT 서비스를 사용해야 합니다
            // 여기서는 임시로 빈 텍스트 반환
            android.util.Log.d("SpeechToText", "Note: Real STT API integration needed")
            
            // TODO: 실제 STT API 구현
            // 옵션 1: OpenAI Whisper API (유료)
            // 옵션 2: Google Cloud Speech-to-Text (유료)
            // 옵션 3: Azure Speech Services (유료)
            // 옵션 4: Assembly AI (무료 티어 있음)
            // 옵션 5: 로컬 Whisper 모델 사용
            
            Result.success("[오디오 전사를 위해서는 실제 STT API 키가 필요합니다. 현재는 테스트 텍스트입니다.]")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Gemini를 사용하여 전사 결과 정제
     */
    private suspend fun refineTranscriptionWithGemini(rawTranscription: String): Result<TranscriptionResult> = withContext(Dispatchers.IO) {
        try {
            val prompt = """
                다음 오디오 전사 텍스트를 정리하고 구조화해주세요:
                
                원본 전사:
                $rawTranscription
                
                요구사항:
                1. 문장 부호 추가 및 문법 교정
                2. 화자 구분 (가능한 경우)
                3. 투자 관련 핵심 내용 강조
                4. 숫자, 기업명, 날짜 정확히 표시
                5. 불필요한 반복이나 더듬거림 제거
                
                정리된 전사:
            """.trimIndent()
            
            val response = geminiModel.generateContent(prompt)
            val refinedText = response.text ?: rawTranscription
            
            Result.success(
                TranscriptionResult(
                    fullText = refinedText,
                    segments = parseTranscriptionSegments(refinedText),
                    language = LANGUAGE_CODE,
                    confidence = 0.85
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("SpeechToText", "Failed to refine transcription", e)
            Result.failure(e)
        }
    }
    
    private fun parseTranscriptionSegments(text: String): List<TranscriptionSegment> {
        val segments = mutableListOf<TranscriptionSegment>()
        val lines = text.split("\n").filter { it.isNotBlank() }
        
        lines.forEachIndexed { index, line ->
            segments.add(
                TranscriptionSegment(
                    text = line.trim(),
                    startTime = index * 5000L,
                    endTime = (index + 1) * 5000L,
                    speaker = if (line.contains(":")) {
                        line.substringBefore(":").trim()
                    } else {
                        "Speaker"
                    }
                )
            )
        }
        
        return segments
    }
    
    /**
     * Android 내장 Speech Recognizer를 사용한 전사
     * 실시간 오디오나 짧은 클립에 적합
     */
    suspend fun transcribeWithAndroidRecognizer(
        audioFile: File
    ): Result<TranscriptionResult> = suspendCancellableCoroutine { continuation ->
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            continuation.resumeWithException(
                Exception("Speech recognition not available on this device")
            )
            return@suspendCancellableCoroutine
        }
        
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANGUAGE_CODE)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        
        val fullTranscript = StringBuilder()
        val segments = mutableListOf<TranscriptionSegment>()
        
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NETWORK -> "네트워크 오류"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "네트워크 타임아웃"
                    SpeechRecognizer.ERROR_NO_MATCH -> "일치하는 결과 없음"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "인식기 사용 중"
                    SpeechRecognizer.ERROR_SERVER -> "서버 오류"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "음성 입력 타임아웃"
                    else -> "알 수 없는 오류"
                }
                recognizer.destroy()
                continuation.resumeWithException(Exception(errorMessage))
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val text = matches[0]
                    fullTranscript.append(text).append(" ")
                    segments.add(
                        TranscriptionSegment(
                            text = text,
                            startTime = System.currentTimeMillis(),
                            endTime = System.currentTimeMillis(),
                            speaker = "Speaker 1"
                        )
                    )
                }
                recognizer.destroy()
                continuation.resume(
                    Result.success(
                        TranscriptionResult(
                            fullText = fullTranscript.toString().trim(),
                            segments = segments,
                            language = LANGUAGE_CODE,
                            confidence = 0.85
                        )
                    )
                )
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                // 부분 결과 처리 (옵션)
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        
        recognizer.startListening(intent)
    }
    
    /**
     * 긴 오디오를 청크로 나누어 전사
     */
    suspend fun transcribeLongAudio(
        audioFile: File,
        chunkDurationSeconds: Int = 60
    ): Result<TranscriptionResult> = withContext(Dispatchers.IO) {
        try {
            val audioService = AudioExtractionService(context)
            val chunksResult = audioService.splitAudioIntoChunks(
                audioFile.absolutePath,
                chunkDurationSeconds
            )
            
            if (chunksResult.isFailure) {
                return@withContext Result.failure(chunksResult.exceptionOrNull()!!)
            }
            
            val chunks = chunksResult.getOrNull() ?: emptyList()
            val allSegments = mutableListOf<TranscriptionSegment>()
            val fullText = StringBuilder()
            
            chunks.forEachIndexed { index, chunk ->
                val result = transcribeWithGemini(chunk)
                if (result.isSuccess) {
                    val transcription = result.getOrNull()!!
                    fullText.append(transcription.fullText).append(" ")
                    allSegments.addAll(transcription.segments)
                }
            }
            
            Result.success(
                TranscriptionResult(
                    fullText = fullText.toString().trim(),
                    segments = allSegments,
                    language = LANGUAGE_CODE,
                    confidence = 0.9
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 전사 결과를 정제하고 구조화
     */
    private fun parseTranscription(rawText: String): TranscriptionResult {
        val segments = mutableListOf<TranscriptionSegment>()
        val lines = rawText.lines()
        
        var currentTime = 0L
        lines.forEach { line ->
            if (line.isNotBlank()) {
                // 타임스탬프와 화자 정보 파싱
                val timestampRegex = """\[(\d{2}:\d{2}:\d{2})\]""".toRegex()
                val speakerRegex = """^.*?([^:]+):(.*)$""".toRegex()
                
                val timestampMatch = timestampRegex.find(line)
                val timestamp = timestampMatch?.groupValues?.getOrNull(1)
                
                val cleanLine = line.replace(timestampRegex, "").trim()
                val speakerMatch = speakerRegex.find(cleanLine)
                
                val speaker = speakerMatch?.groupValues?.getOrNull(1)?.trim() ?: "Unknown"
                val content = speakerMatch?.groupValues?.getOrNull(2)?.trim() ?: cleanLine
                
                if (content.isNotBlank()) {
                    segments.add(
                        TranscriptionSegment(
                            text = content,
                            startTime = parseTimestamp(timestamp) ?: currentTime,
                            endTime = currentTime + 5000, // 예상 종료 시간
                            speaker = speaker
                        )
                    )
                    currentTime += 5000
                }
            }
        }
        
        return TranscriptionResult(
            fullText = segments.joinToString(" ") { it.text },
            segments = segments,
            language = LANGUAGE_CODE,
            confidence = 0.85
        )
    }
    
    private fun parseTimestamp(timestamp: String?): Long? {
        if (timestamp == null) return null
        
        return try {
            val parts = timestamp.split(":")
            val hours = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val seconds = parts.getOrNull(2)?.toIntOrNull() ?: 0
            
            ((hours * 3600) + (minutes * 60) + seconds) * 1000L
        } catch (e: Exception) {
            null
        }
    }
}

data class TranscriptionResult(
    val fullText: String,
    val segments: List<TranscriptionSegment>,
    val language: String,
    val confidence: Double
)

data class TranscriptionSegment(
    val text: String,
    val startTime: Long,
    val endTime: Long,
    val speaker: String
)