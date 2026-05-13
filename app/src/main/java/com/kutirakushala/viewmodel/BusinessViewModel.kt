package com.kutirakushala.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.kutirakushala.data.model.Business
import com.kutirakushala.data.model.Product
import com.kutirakushala.data.repository.BusinessRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BusinessViewModel : ViewModel() {
    private val repo = BusinessRepository()

    private val _businesses = MutableStateFlow<List<Business>>(emptyList())
    val businesses: StateFlow<List<Business>> = _businesses

    private val _myBusiness = MutableStateFlow<Business?>(null)
    val myBusiness: StateFlow<Business?> = _myBusiness

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Active Firestore snapshot listener — cancelled when ViewModel is cleared
    private var productsListener: ListenerRegistration? = null

    fun loadAllBusinesses(category: String? = null) = viewModelScope.launch {
        _loading.value = true
        try { _businesses.value = repo.getAllBusinesses(category) }
        catch (e: Exception) { _error.value = e.message }
        finally { _loading.value = false }
    }

    fun loadMyBusiness(uid: String) = viewModelScope.launch {
        try { _myBusiness.value = repo.getBusiness(uid) }
        catch (e: Exception) { _error.value = e.message }
    }

    /** Real-time listener — any Firestore stock/price change instantly
     *  pushes to all screens observing [products]. */
    fun loadProducts(businessId: String) {
        productsListener?.remove()
        _loading.value = true
        productsListener = repo.listenToProducts(businessId) { updated ->
            _products.value = updated
            _loading.value = false
        }
    }

    fun saveBusiness(business: Business) = viewModelScope.launch {
        _loading.value = true
        try {
            if (business.id.isEmpty()) repo.createBusiness(business)
            else repo.updateBusiness(business)
            _myBusiness.value = business
        } catch (e: Exception) { _error.value = e.message }
        finally { _loading.value = false }
    }

    fun updateCapacity(businessId: String, units: Int, ready: Boolean) = viewModelScope.launch {
        try {
            repo.updateCapacity(businessId, units, ready)
            _myBusiness.value = _myBusiness.value?.copy(
                capacityThisWeek = units,
                capacityReady    = ready
            )
        } catch (e: Exception) { _error.value = e.message }
    }

    fun addProduct(businessId: String, product: Product) = viewModelScope.launch {
        try {
            repo.addProduct(businessId, product)
        } catch (e: Exception) { _error.value = e.message }
    }

    fun deleteProduct(businessId: String, productId: String) = viewModelScope.launch {
        try {
            repo.deleteProduct(businessId, productId)
            _products.value = _products.value.filter { it.id != productId }
        } catch (e: Exception) { _error.value = e.message }
    }

    fun updateProduct(businessId: String, product: Product) = viewModelScope.launch {
        try {
            repo.updateProduct(businessId, product)
            _products.value = _products.value.map { if (it.id == product.id) product else it }
        } catch (e: Exception) { _error.value = e.message }
    }

    fun updateStockQty(businessId: String, productId: String, newQty: Int) = viewModelScope.launch {
        try {
            repo.updateStockQty(businessId, productId, newQty)
            _products.value = _products.value.map {
                if (it.id == productId) it.copy(stockQty = newQty) else it
            }
        } catch (e: Exception) { _error.value = e.message }
    }

    fun uploadProfileImage(uid: String, uri: Uri, onDone: (String) -> Unit) =
        viewModelScope.launch {
            try { onDone(repo.uploadProfileImage(uid, uri)) }
            catch (e: Exception) { _error.value = e.message }
        }

    /** Upload one team/family photo at [index] and return the download URL */
    fun uploadTeamPhoto(uid: String, index: Int, uri: Uri, onDone: (String) -> Unit) =
        viewModelScope.launch {
            _loading.value = true
            try { onDone(repo.uploadTeamPhoto(uid, index, uri)) }
            catch (e: Exception) { _error.value = e.message }
            finally { _loading.value = false }
        }

    /** Upload a product photo and return the download URL */
    fun uploadProductImage(productId: String, uri: Uri, onDone: (String) -> Unit) =
        viewModelScope.launch {
            _loading.value = true
            try { onDone(repo.uploadProductImage(productId, uri)) }
            catch (e: Exception) { _error.value = e.message }
            finally { _loading.value = false }
        }

    fun clearError() { _error.value = null }

    override fun onCleared() {
        super.onCleared()
        productsListener?.remove()
    }
}
