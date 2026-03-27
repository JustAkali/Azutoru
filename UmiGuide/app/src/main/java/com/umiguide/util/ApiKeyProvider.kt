package com.umiguide.util

import com.umiguide.BuildConfig

object ApiKeyProvider {
    fun getGeminiApiKey(): String = BuildConfig.GEMINI_API_KEY
}
