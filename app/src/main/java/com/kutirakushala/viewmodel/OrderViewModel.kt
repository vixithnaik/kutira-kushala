package com.kutirakushala.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutirakushala.data.model.Order
import com.kutirakushala.data.model.OrderStatus
import com.kutirakushala.data.repository.OrderRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class OrderViewModel : ViewModel() {

    private val repo = OrderRepository()

    private val _orders  = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error   = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Guards against duplicate Firestore listeners if a load function is called twice.
    private var ordersJob: kotlinx.coroutines.Job? = null

    // Tracks the count of orders at the time the user last viewed alerts.
    // Badge = current relevant count minus last-seen count.
    private val _lastSeenAlertCount = MutableStateFlow(0)

    // For sellers: pending orders are the "new" alerts (orders awaiting action).
    // For buyers:  accepted/declined/completed orders are the "new" alerts.
    // We compute both and expose a single unreadAlertsCount that the UI uses.
    // The UI calls markAlertsViewed() when the alerts tab is opened.

    val pendingCount: StateFlow<Int> = _orders
        .map { list -> list.count { it.status == OrderStatus.PENDING.name } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Total "actionable" alerts: pending (for seller) + status-changed (for buyer).
    // The dashboard decides which role to use; both roles share this ViewModel instance.
    private val _totalAlertCount = MutableStateFlow(0)

    // Unread = total alerts seen so far minus what the user last acknowledged.
    val unreadAlertsCount: StateFlow<Int> = combine(_totalAlertCount, _lastSeenAlertCount) { total, seen ->
        maxOf(0, total - seen)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** Call this when the user opens the Alerts tab. Clears the badge. */
    fun markAlertsViewed() {
        _lastSeenAlertCount.value = _totalAlertCount.value
    }

    fun loadBuyerOrders(buyerUid: String) {
        ordersJob?.cancel()
        ordersJob = viewModelScope.launch {
            repo.getBuyerOrders(buyerUid).collect { list ->
                _orders.value = list
                // For buyers, alerts = orders that changed status (accepted/declined/completed)
                _totalAlertCount.value = list.count {
                    it.status == OrderStatus.ACCEPTED.name ||
                            it.status == OrderStatus.DECLINED.name ||
                            it.status == OrderStatus.COMPLETED.name
                }
            }
        }
    }

    fun loadSellerOrders(sellerUid: String) {
        ordersJob?.cancel()
        ordersJob = viewModelScope.launch {
            repo.getSellerOrders(sellerUid).collect { list ->
                _orders.value = list
                // For sellers, alerts = pending orders waiting for their action
                _totalAlertCount.value = list.count { it.status == OrderStatus.PENDING.name }
            }
        }
    }

    fun placeOrder(
        order: Order,
        onSuccess: (String) -> Unit = {}
    ) = viewModelScope.launch {
        _loading.value = true
        try {
            val id = repo.placeOrder(order)
            onSuccess(id)
        } catch (e: Exception) {
            _error.value = "Could not place order: ${e.message}"
        } finally {
            _loading.value = false
        }
    }

    fun acceptOrder(orderId: String) = viewModelScope.launch {
        try { repo.updateStatus(orderId, OrderStatus.ACCEPTED) }
        catch (e: Exception) { _error.value = "Error: ${e.message}" }
    }

    fun acceptOrderWithDelivery(orderId: String, expectedDelivery: String) = viewModelScope.launch {
        try { repo.acceptWithDelivery(orderId, expectedDelivery) }
        catch (e: Exception) { _error.value = "Error: ${e.message}" }
    }

    fun declineOrder(orderId: String) = viewModelScope.launch {
        try { repo.updateStatus(orderId, OrderStatus.DECLINED) }
        catch (e: Exception) { _error.value = "Error: ${e.message}" }
    }

    fun completeOrder(orderId: String) = viewModelScope.launch {
        try { repo.updateStatus(orderId, OrderStatus.COMPLETED) }
        catch (e: Exception) { _error.value = "Error: ${e.message}" }
    }

    fun clearError() { _error.value = null }
}