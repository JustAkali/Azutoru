package com.umiguide.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.umiguide.data.model.ChatMessage
import com.umiguide.data.model.Place
import com.umiguide.data.remote.Content
import com.umiguide.data.remote.GeminiApiService
import com.umiguide.data.remote.GeminiRequest
import com.umiguide.data.remote.Part
import com.umiguide.data.remote.SystemInstruction
import com.umiguide.util.ApiKeyProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val apiService = GeminiApiService.create()
    private val conversationHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                content = "Merhaba! Ben UmiGuide, seyahat asistanınız. Gitmek istediğiniz yerler hakkında sorular sorabilirsiniz. \uD83C\uDF0D",
                isFromUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val systemPrompt = SystemInstruction(
        parts = listOf(
            Part(
                "Sen UmiGuide adında yardımcı bir seyahat asistanısın. Türkçe yanıt ver. " +
                "Kullanıcılara gidilecek yerler, turistik noktalar, restoranlar ve seyahat önerileri konusunda yardım et. " +
                "Bir yer önerdiğinde, koordinatları şu formatta ekle: [PLACE: isim | enlem | boylam] " +
                "Örnek: [PLACE: Ayasofya | 41.0086 | 28.9802] " +
                "Bu format sayesinde uygulama önerdiğin yerleri haritada gösterebilir."
            )
        )
    )

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val userMessage = ChatMessage(content = text, isFromUser = true)
        _messages.value = _messages.value + userMessage

        conversationHistory.add(Content(parts = listOf(Part(text)), role = "user"))

        _isLoading.value = true

        viewModelScope.launch {
            try {
                val apiKey = ApiKeyProvider.getGeminiApiKey()
                if (apiKey.isBlank()) {
                    addErrorMessage("Gemini API anahtarı ayarlanmamış. local.properties dosyasına GEMINI_API_KEY ekleyin.")
                    return@launch
                }

                val request = GeminiRequest(
                    contents = conversationHistory.toList(),
                    systemInstruction = systemPrompt
                )

                val response = apiService.generateContent(apiKey, request)
                val responseText = response.candidates
                    ?.firstOrNull()?.content?.parts
                    ?.firstOrNull()?.text ?: "Yanıt alınamadı."

                conversationHistory.add(
                    Content(parts = listOf(Part(responseText)), role = "model")
                )

                val places = parsePlaces(responseText)
                val cleanText = removePlaceTags(responseText)

                val aiMessage = ChatMessage(
                    content = cleanText,
                    isFromUser = false,
                    suggestedPlaces = places
                )
                _messages.value = _messages.value + aiMessage
            } catch (e: Exception) {
                addErrorMessage("Hata: ${e.localizedMessage ?: "Bilinmeyen hata"}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun addErrorMessage(text: String) {
        val errorMessage = ChatMessage(content = text, isFromUser = false)
        _messages.value = _messages.value + errorMessage
        _isLoading.value = false
    }

    companion object {
        private val PLACE_REGEX = """\[PLACE:\s*(.+?)\s*\|\s*(-?\d+\.?\d*)\s*\|\s*(-?\d+\.?\d*)\]""".toRegex()

        fun parsePlaces(text: String): List<Place> {
            return PLACE_REGEX.findAll(text).mapNotNull { match ->
                try {
                    Place(
                        name = match.groupValues[1].trim(),
                        latitude = match.groupValues[2].toDouble(),
                        longitude = match.groupValues[3].toDouble()
                    )
                } catch (e: NumberFormatException) {
                    null
                }
            }.toList()
        }

        fun removePlaceTags(text: String): String {
            return text.replace(PLACE_REGEX, "").trim()
        }
    }
}
