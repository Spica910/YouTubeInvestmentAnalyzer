package com.yourinvestment.analyzer.util

import android.content.Context
import java.util.Properties

/**
 * API 키를 local.properties에서 읽어오는 헬퍼 클래스
 * BuildConfig 대체용
 */
object ApiKeyProvider {

    private var properties: Properties? = null

    fun initialize(context: Context) {
        if (properties != null) return

        properties = Properties()
        try {
            // assets에서 local.properties 읽기
            context.assets.open("local.properties").use { inputStream ->
                properties?.load(inputStream)
            }
        } catch (e: Exception) {
            // assets에 없으면 기본값 사용
            android.util.Log.w("ApiKeyProvider", "local.properties not found in assets", e)
        }
    }

    val GEMINI_API_KEY: String
        get() = properties?.getProperty("GEMINI_API_KEY", "") ?: ""

    val YOUTUBE_API_KEY: String
        get() = properties?.getProperty("YOUTUBE_API_KEY", "") ?: ""
}
