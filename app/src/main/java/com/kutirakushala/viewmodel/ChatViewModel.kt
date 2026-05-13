package com.kutirakushala.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutirakushala.data.model.ChatMessage
import com.kutirakushala.data.repository.GeminiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ChatViewModel(apiKey: String) : ViewModel() {
    // FIX: GeminiRepository is now lazy — safe to construct here
    private val repo = GeminiRepository(apiKey)

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(ChatMessage(role = "model",
            text = "Namaskara! 🙏 I'm Kushala AI. Ask me about cottage industry products, " +
                   "pricing, or how to find the right supplier. How can I help you today?"))
    )
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _isTyping = MutableStateFlow(false)
    val isTyping: StateFlow<Boolean> = _isTyping

    // FIX: Expose error so UI can display it instead of silently failing
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun send(text: String) = viewModelScope.launch {
        if (text.isBlank()) return@launch

        // Add user message immediately so UI updates right away
        _messages.value = _messages.value + ChatMessage(role = "user", text = text)
        _isTyping.value = true
        _error.value    = null

        try {
            val reply = repo.chat(text)
            // FIX: Add AI reply to the SAME list reference — don't replace list
            _messages.value = _messages.value + ChatMessage(role = "model", text = reply)
        } catch (e: Exception) {
            // FIX: Show a readable error message in chat instead of swallowing it
            val errorText = when {
                e.message?.contains("API key", ignoreCase = true) == true ->
                    "⚠️ API key error. Please check your Gemini key in strings.xml."
                e.message?.contains("network", ignoreCase = true) == true ||
                e.message?.contains("connect", ignoreCase = true) == true ->
                    "⚠️ No internet connection. Please check your network and try again."
                e.message?.contains("quota", ignoreCase = true) == true ->
                    "⚠️ API quota exceeded. Please wait a minute and try again."
                else ->
                    "⚠️ Error: ${e.message?.take(80) ?: "Unknown error"}. Please try again."
            }
            _messages.value = _messages.value + ChatMessage(role = "model", text = errorText)
            _error.value = e.message
        } finally {
            _isTyping.value = false
        }
    }

    fun generateDescription(
        productName: String, material: String, category: String,
        onResult: (String) -> Unit
    ) = viewModelScope.launch {
        try { onResult(repo.generateProductDescription(productName, material, category)) }
        catch (e: Exception) { onResult("Error: ${e.message?.take(60)}") }
    }

    fun suggestPrice(
        productName: String, material: String, hours: Float,
        onResult: (String) -> Unit
    ) = viewModelScope.launch {
        try { onResult(repo.suggestPrice(productName, material, hours)) }
        catch (e: Exception) { onResult("Error: ${e.message?.take(60)}") }
    }

    fun clearError() { _error.value = null }
}
