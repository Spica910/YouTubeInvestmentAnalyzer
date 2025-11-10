package com.yourinvestment.analyzer.data.api

import android.util.Log
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.youtube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

class YouTubeApiService(
    private val apiKey: String
) {
    companion object {
        private const val TAG = "YouTubeApiService"
    }

    private val youtube = YouTube.Builder(
        GoogleNetHttpTransport.newTrustedTransport(),
        GsonFactory.getDefaultInstance(),
        null
    ).setApplicationName("YouTube Investment Analyzer").build()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    
    suspend fun searchChannels(
        query: String,
        maxResults: Long = 10
    ): List<ChannelSearchResult> = withContext(Dispatchers.IO) {
        try {
            val searchRequest = youtube.search()
                .list(listOf("snippet"))
                .setQ(query)
                .setType(listOf("channel"))
                .setMaxResults(maxResults)
                .setKey(apiKey)
                .setRelevanceLanguage("ko") // 한국어 우선
            
            val searchResponse = searchRequest.execute()
            
            searchResponse.items.map { item ->
                ChannelSearchResult(
                    channelId = item.snippet.channelId,
                    channelTitle = item.snippet.channelTitle,
                    description = item.snippet.description,
                    thumbnailUrl = item.snippet.thumbnails.default.url,
                    publishedAt = item.snippet.publishedAt.value
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    suspend fun getVideoSubtitles(videoId: String): String? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "자막 추출 시작: $videoId")

            // 1. YouTube 비디오 페이지 HTML 가져오기
            val videoUrl = "https://www.youtube.com/watch?v=$videoId"
            val request = Request.Builder()
                .url(videoUrl)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .addHeader("Accept-Language", "ko-KR,ko;q=0.9,en-US;q=0.8,en;q=0.7")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                Log.e(TAG, "비디오 페이지 로드 실패: ${response.code}")
                return@withContext null
            }

            val html = response.body?.string() ?: return@withContext null

            // 2. 자막 트랙 정보 추출
            val captionTracks = extractCaptionTracks(html)
            if (captionTracks.isEmpty()) {
                Log.w(TAG, "자막 트랙을 찾을 수 없습니다")
                return@withContext null
            }

            Log.d(TAG, "발견된 자막 트랙: ${captionTracks.size}개")

            // 3. 언어 우선순위: 한국어 > 영어 > 기타
            val preferredTrack = captionTracks.find { it.languageCode == "ko" }
                ?: captionTracks.find { it.languageCode == "en" }
                ?: captionTracks.firstOrNull()

            if (preferredTrack == null) {
                Log.w(TAG, "사용 가능한 자막이 없습니다")
                return@withContext null
            }

            Log.d(TAG, "선택된 자막: ${preferredTrack.languageCode} (${preferredTrack.name})")

            // 4. 자막 데이터 다운로드
            val subtitleRequest = Request.Builder()
                .url(preferredTrack.baseUrl)
                .addHeader("User-Agent", "Mozilla/5.0")
                .build()

            val subtitleResponse = httpClient.newCall(subtitleRequest).execute()
            if (!subtitleResponse.isSuccessful) {
                Log.e(TAG, "자막 다운로드 실패: ${subtitleResponse.code}")
                return@withContext null
            }

            val subtitleXml = subtitleResponse.body?.string() ?: return@withContext null

            // 5. XML 파싱하여 텍스트 추출
            val transcript = parseTranscriptXml(subtitleXml)

            Log.d(TAG, "자막 추출 완료: ${transcript.length}자")
            transcript

        } catch (e: Exception) {
            Log.e(TAG, "자막 추출 중 오류", e)
            null
        }
    }

    private fun extractCaptionTracks(html: String): List<CaptionTrack> {
        try {
            // ytInitialPlayerResponse JSON 추출
            val pattern = """"captionTracks":\s*(\[.*?\])""".toRegex()
            val match = pattern.find(html) ?: return emptyList()

            val captionTracksJson = match.groupValues[1]
            val jsonArray = JSONArray(captionTracksJson)

            val tracks = mutableListOf<CaptionTrack>()
            for (i in 0 until jsonArray.length()) {
                val track = jsonArray.getJSONObject(i)
                tracks.add(
                    CaptionTrack(
                        baseUrl = track.getString("baseUrl"),
                        languageCode = track.getJSONObject("languageCode").getString("simpleText"),
                        name = track.getJSONObject("name").getString("simpleText"),
                        isTranslatable = track.optBoolean("isTranslatable", false)
                    )
                )
            }

            return tracks
        } catch (e: Exception) {
            Log.e(TAG, "자막 트랙 추출 실패", e)
            return emptyList()
        }
    }

    private fun parseTranscriptXml(xml: String): String {
        try {
            // XML에서 <text> 태그 추출
            val textPattern = """<text[^>]*>(.*?)</text>""".toRegex(RegexOption.DOT_MATCHES_ALL)
            val matches = textPattern.findAll(xml)

            val transcript = StringBuilder()
            for (match in matches) {
                val text = match.groupValues[1]
                // HTML 엔티티 디코드
                val decoded = decodeHtmlEntities(text)
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .replace("\n", " ")
                    .trim()

                if (decoded.isNotEmpty()) {
                    transcript.append(decoded).append(" ")
                }
            }

            return transcript.toString().trim()
        } catch (e: Exception) {
            Log.e(TAG, "XML 파싱 실패", e)
            return ""
        }
    }

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
    }
    
    suspend fun searchVideos(
        query: String? = null,
        channelId: String? = null,
        maxResults: Long = 10
    ): List<VideoInfo> = withContext(Dispatchers.IO) {
        try {
            val searchRequest = youtube.search()
                .list(listOf("snippet"))
                .setMaxResults(maxResults)
                .setType(listOf("video"))
                .setKey(apiKey)
                .setOrder("date")
                .setRelevanceLanguage("ko")
            
            if (!query.isNullOrEmpty()) {
                searchRequest.q = query
            }
            if (!channelId.isNullOrEmpty()) {
                searchRequest.channelId = channelId
            }
            
            val searchResponse = searchRequest.execute()
            
            searchResponse.items.map { item ->
                VideoInfo(
                    videoId = item.id.videoId,
                    title = item.snippet.title,
                    description = item.snippet.description,
                    channelId = item.snippet.channelId,
                    channelTitle = item.snippet.channelTitle,
                    publishedAt = item.snippet.publishedAt.value,
                    thumbnailUrl = item.snippet.thumbnails?.high?.url
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    suspend fun getChannelDetails(channelId: String): ChannelDetails? = withContext(Dispatchers.IO) {
        try {
            val channelRequest = youtube.channels()
                .list(listOf("snippet", "statistics", "contentDetails"))
                .setId(listOf(channelId))
                .setKey(apiKey)
            
            val channelResponse = channelRequest.execute()
            
            channelResponse.items.firstOrNull()?.let { channel ->
                ChannelDetails(
                    channelId = channel.id,
                    title = channel.snippet.title,
                    description = channel.snippet.description,
                    customUrl = channel.snippet.customUrl,
                    publishedAt = channel.snippet.publishedAt.value,
                    thumbnailUrl = channel.snippet.thumbnails.high.url,
                    viewCount = channel.statistics.viewCount.toLong(),
                    subscriberCount = channel.statistics.subscriberCount.toLong(),
                    videoCount = channel.statistics.videoCount.toLong(),
                    country = channel.snippet.country,
                    keywords = channel.brandingSettings?.channel?.keywords?.split(",")?.map { it.trim() }
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun getChannelVideos(
        channelId: String,
        maxResults: Long = 10
    ): List<VideoInfo> = searchVideos(channelId = channelId, maxResults = maxResults)
    
    suspend fun getVideoDetails(videoId: String): VideoDetails? = withContext(Dispatchers.IO) {
        try {
            val videoRequest = youtube.videos()
                .list(listOf("snippet", "statistics", "contentDetails"))
                .setId(listOf(videoId))
                .setKey(apiKey)
            
            val videoResponse = videoRequest.execute()
            
            videoResponse.items.firstOrNull()?.let { video ->
                VideoDetails(
                    videoId = video.id,
                    title = video.snippet.title,
                    description = video.snippet.description,
                    channelId = video.snippet.channelId,
                    channelTitle = video.snippet.channelTitle,
                    publishedAt = video.snippet.publishedAt.value,
                    thumbnailUrl = video.snippet.thumbnails?.high?.url,
                    duration = video.contentDetails.duration,
                    viewCount = video.statistics.viewCount.toLong(),
                    likeCount = video.statistics.likeCount?.toLong(),
                    commentCount = video.statistics.commentCount?.toLong(),
                    tags = video.snippet.tags
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun getVideoComments(
        videoId: String,
        maxResults: Long = 100
    ): List<CommentInfo> = withContext(Dispatchers.IO) {
        try {
            val commentRequest = youtube.commentThreads()
                .list(listOf("snippet"))
                .setVideoId(videoId)
                .setMaxResults(maxResults)
                .setOrder("relevance")
                .setKey(apiKey)
            
            val commentResponse = commentRequest.execute()
            
            commentResponse.items.map { item ->
                CommentInfo(
                    commentId = item.id,
                    videoId = videoId,
                    textDisplay = item.snippet.topLevelComment.snippet.textDisplay,
                    authorDisplayName = item.snippet.topLevelComment.snippet.authorDisplayName,
                    likeCount = item.snippet.topLevelComment.snippet.likeCount ?: 0,
                    publishedAt = item.snippet.topLevelComment.snippet.publishedAt.value
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

data class ChannelSearchResult(
    val channelId: String,
    val channelTitle: String,
    val description: String?,
    val thumbnailUrl: String?,
    val publishedAt: Long
)

data class VideoInfo(
    val videoId: String,
    val title: String,
    val description: String?,
    val channelId: String,
    val channelTitle: String,
    val publishedAt: Long,
    val thumbnailUrl: String?
)

data class VideoDetails(
    val videoId: String,
    val title: String,
    val description: String?,
    val channelId: String,
    val channelTitle: String,
    val publishedAt: Long,
    val thumbnailUrl: String?,
    val duration: String?,
    val viewCount: Long,
    val likeCount: Long?,
    val commentCount: Long?,
    val tags: List<String>?
)

data class ChannelDetails(
    val channelId: String,
    val title: String,
    val description: String?,
    val customUrl: String?,
    val publishedAt: Long,
    val thumbnailUrl: String?,
    val viewCount: Long,
    val subscriberCount: Long,
    val videoCount: Long,
    val country: String?,
    val keywords: List<String>?
)

data class CommentInfo(
    val commentId: String,
    val videoId: String,
    val textDisplay: String,
    val authorDisplayName: String,
    val likeCount: Long,
    val publishedAt: Long
)

data class CaptionTrack(
    val baseUrl: String,
    val languageCode: String,
    val name: String,
    val isTranslatable: Boolean
)