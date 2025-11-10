package com.yourinvestment.analyzer.analysis.engine

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Android 내장 음성 인식 서비스를 사용한 STT 구현
 * 무료로 사용 가능하며 오프라인에서도 작동
 */
class AndroidSpeechRecognitionService(
    private val context: Context
) {
    companion object {
        private const val TAG = "AndroidSTT"
        private const val CHUNK_DURATION_MS = 30000 // 30초씩 처리
        private const val SPEECH_TIMEOUT_MS = 5000 // 5초 무음 시 종료
    }
    
    private var speechRecognizer: SpeechRecognizer? = null
    private val resultChannel = Channel<String>(Channel.UNLIMITED)
    
    /**
     * 오디오 파일을 텍스트로 변환
     */
    suspend fun transcribeAudioFile(
        audioFile: File,
        language: String = "ko-KR"
    ): Result<String> = withContext(Dispatchers.Main) {
        try {
            android.util.Log.d(TAG, "Starting transcription of ${audioFile.name}")
            
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                android.util.Log.e(TAG, "Speech recognition not available")
                return@withContext Result.failure(
                    Exception("음성 인식을 사용할 수 없습니다. 기기 설정을 확인해주세요.")
                )
            }
            
            // 오디오 파일 재생하면서 실시간 음성 인식
            val transcription = transcribeWithPlayback(audioFile, language)
            
            if (transcription.isNotEmpty()) {
                android.util.Log.d(TAG, "Transcription successful: ${transcription.length} chars")
                Result.success(transcription)
            } else {
                android.util.Log.w(TAG, "Empty transcription result")
                Result.failure(Exception("음성을 인식하지 못했습니다"))
            }
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Transcription failed", e)
            Result.failure(e)
        } finally {
            cleanup()
        }
    }
    
    /**
     * 오디오를 재생하면서 실시간으로 음성 인식
     */
    private suspend fun transcribeWithPlayback(
        audioFile: File,
        language: String
    ): String = suspendCancellableCoroutine { continuation ->
        val transcripts = mutableListOf<String>()
        var mediaPlayer: MediaPlayer? = null
        
        try {
            // MediaPlayer 설정
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
            }
            
            // SpeechRecognizer 초기화
            initializeSpeechRecognizer(language) { result ->
                transcripts.add(result)
            }
            
            // 오디오 재생 시작
            mediaPlayer.start()
            android.util.Log.d(TAG, "Audio playback started")
            
            // 재생 완료 대기
            mediaPlayer.setOnCompletionListener {
                android.util.Log.d(TAG, "Audio playback completed")
                val fullTranscript = transcripts.joinToString(" ")
                if (continuation.isActive) {
                    continuation.resume(fullTranscript)
                }
            }
            
            // 에러 처리
            mediaPlayer.setOnErrorListener { _, what, extra ->
                android.util.Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                if (continuation.isActive) {
                    continuation.resume("")
                }
                false
            }
            
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Playback failed", e)
            if (continuation.isActive) {
                continuation.resume("")
            }
        }
        
        continuation.invokeOnCancellation {
            mediaPlayer?.release()
            cleanup()
        }
    }
    
    /**
     * 실시간 음성 스트림 인식
     */
    fun recognizeLiveStream(language: String = "ko-KR"): Flow<String> = flow {
        val recognition = startContinuousRecognition(language)
        
        recognition.collect { text ->
            emit(text)
        }
    }.flowOn(Dispatchers.Main)
    
    /**
     * 연속 음성 인식 시작
     */
    private fun startContinuousRecognition(language: String): Flow<String> = channelFlow {
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = createRecognizerIntent(language, continuous = true)
        
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                android.util.Log.d(TAG, "Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                android.util.Log.d(TAG, "Speech started")
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // 음성 레벨 변화
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // 오디오 버퍼
            }
            
            override fun onEndOfSpeech() {
                android.util.Log.d(TAG, "Speech ended")
            }
            
            override fun onError(error: Int) {
                val errorMsg = getErrorMessage(error)
                android.util.Log.e(TAG, "Recognition error: $errorMsg")
                
                // 오류 후 재시작 (네트워크 오류 제외)
                if (error != SpeechRecognizer.ERROR_NETWORK && 
                    error != SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                    recognizer.startListening(intent)
                }
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val text = matches[0]
                    android.util.Log.d(TAG, "Recognized: $text")
                    trySend(text)
                }
                
                // 연속 인식을 위해 재시작
                recognizer.startListening(intent)
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(
                    SpeechRecognizer.RESULTS_RECOGNITION
                )
                partial?.firstOrNull()?.let { text ->
                    android.util.Log.v(TAG, "Partial: $text")
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                android.util.Log.v(TAG, "Event: $eventType")
            }
        })
        
        recognizer.startListening(intent)
        
        awaitClose {
            recognizer.destroy()
        }
    }.flowOn(Dispatchers.Main)
    
    /**
     * SpeechRecognizer 초기화
     */
    private fun initializeSpeechRecognizer(
        language: String,
        onResult: (String) -> Unit
    ) {
        cleanup()
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = createRecognizerIntent(language)
        
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                android.util.Log.d(TAG, "Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                android.util.Log.d(TAG, "Speech beginning")
            }
            
            override fun onRmsChanged(rmsdB: Float) {}
            
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                android.util.Log.d(TAG, "Speech ended")
            }
            
            override fun onError(error: Int) {
                android.util.Log.e(TAG, "Error: ${getErrorMessage(error)}")
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onResult(matches[0])
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {}
            
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        
        speechRecognizer?.startListening(intent)
    }
    
    /**
     * RecognizerIntent 생성
     */
    private fun createRecognizerIntent(
        language: String,
        continuous: Boolean = false
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, 
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            
            if (continuous) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 30000)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000)
            }
            
            // 오프라인 우선 설정
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
    }
    
    /**
     * 에러 메시지 변환
     */
    private fun getErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "오디오 녹음 오류"
            SpeechRecognizer.ERROR_CLIENT -> "클라이언트 오류"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "권한 부족"
            SpeechRecognizer.ERROR_NETWORK -> "네트워크 오류"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "네트워크 타임아웃"
            SpeechRecognizer.ERROR_NO_MATCH -> "일치하는 결과 없음"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "인식기 사용 중"
            SpeechRecognizer.ERROR_SERVER -> "서버 오류"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "음성 입력 타임아웃"
            else -> "알 수 없는 오류 ($error)"
        }
    }
    
    /**
     * 리소스 정리
     */
    private fun cleanup() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}