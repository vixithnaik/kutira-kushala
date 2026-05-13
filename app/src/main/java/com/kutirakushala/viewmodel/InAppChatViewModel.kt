package com.kutirakushala.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutirakushala.data.model.ChatThread
import com.kutirakushala.data.model.InAppMessage
import com.kutirakushala.data.repository.GeminiRepository
import com.kutirakushala.data.repository.InAppChatRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class InAppChatViewModel(private val geminiKey: String) : ViewModel() {

    private val repo   = InAppChatRepository()
    private val gemini by lazy { GeminiRepository(geminiKey) }

    private val _threads      = MutableStateFlow<List<ChatThread>>(emptyList())
    val threads: StateFlow<List<ChatThread>> = _threads

    private val _currentRole  = MutableStateFlow("buyer")

    /** Total unread count for the current user's role across all threads */
    val totalUnread: StateFlow<Int> = combine(_threads, _currentRole) { list, role ->
        list.sumOf { if (role == "buyer") it.buyerUnread else it.sellerUnread }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _messages     = MutableStateFlow<List<InAppMessage>>(emptyList())
    val messages: StateFlow<List<InAppMessage>> = _messages

    private val _sending      = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending

    private val _aiSuggestion = MutableStateFlow<String?>(null)
    val aiSuggestion: StateFlow<String?> = _aiSuggestion

    private val _aiLoading    = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading

    private val _error        = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    fun loadBuyerThreads(buyerUid: String) = viewModelScope.launch {
        _currentRole.value = "buyer"
        repo.getBuyerThreads(buyerUid).collect { _threads.value = it }
    }

    fun loadSellerThreads(sellerUid: String) = viewModelScope.launch {
        _currentRole.value = "seller"
        repo.getSellerThreads(sellerUid).collect { _threads.value = it }
    }

    fun loadMessages(threadId: String) = viewModelScope.launch {
        repo.getMessages(threadId).collect { _messages.value = it }
    }

    fun getOrCreateThread(
        buyerUid: String, buyerName: String,
        sellerUid: String, sellerName: String, businessName: String,
        onThreadId: (String) -> Unit
    ) = viewModelScope.launch {
        try {
            val id = repo.getOrCreateThread(buyerUid, buyerName, sellerUid, sellerName, businessName)
            repo.incrementContactTap(sellerUid)
            onThreadId(id)
        } catch (e: Exception) {
            _error.value = "Could not open chat: ${e.message}"
        }
    }

    fun sendMessage(
        threadId: String, senderUid: String, senderName: String,
        senderRole: String, text: String
    ) = viewModelScope.launch {
        if (text.isBlank()) return@launch
        _sending.value = true
        _aiSuggestion.value = null
        try {
            repo.sendMessage(threadId, senderUid, senderName, senderRole, text)
        } catch (e: Exception) {
            _error.value = "Failed to send: ${e.message}"
        } finally {
            _sending.value = false
        }
    }

    fun markRead(threadId: String, role: String) = viewModelScope.launch {
        try { repo.markRead(threadId, role) } catch (_: Exception) {}
    }

    fun suggestSellerReply(
        lastBuyerMessage: String, productName: String,
        capacity: Int, capacityUnit: String, price: Double
    ) = viewModelScope.launch {
        _aiLoading.value = true
        _aiSuggestion.value = null
        try {
            val suggestion = gemini.suggestSellerReply(
                lastBuyerMessage, productName, capacity, capacityUnit, price)
            _aiSuggestion.value = suggestion.ifBlank { "Could not generate suggestion." }
        } catch (e: Exception) {
            _error.value = "AI error: ${e.message}"
        } finally {
            _aiLoading.value = false
        }
    }

    fun suggestBuyerInquiry(
        businessName: String, productName: String, buyerLocation: String,
        onResult: (String) -> Unit
    ) = viewModelScope.launch {
        _aiLoading.value = true
        try {
            val draft = gemini.suggestBuyerInquiry(businessName, productName, buyerLocation)
            onResult(draft)
        } catch (e: Exception) {
            onResult("")
        } finally {
            _aiLoading.value = false
        }
    }

    fun clearAiSuggestion() { _aiSuggestion.value = null }
    private val _sellerProducts = MutableStateFlow<List<com.kutirakushala.data.model.Product>>(emptyList())
    val sellerProducts: StateFlow<List<com.kutirakushala.data.model.Product>> = _sellerProducts

    fun loadProductsForSeller(sellerUid: String) = viewModelScope.launch {
        try { _sellerProducts.value = repo.getProductsForBusiness(sellerUid) }
        catch (_: Exception) {}
    }

    fun clearError()         { _error.value = null }
}