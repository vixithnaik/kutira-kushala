package com.kutirakushala.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kutirakushala.data.model.Address
import com.kutirakushala.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle    : AuthState()
    object Loading : AuthState()
    data class SuccessBuyer (val uid: String, val name: String, val location: String) : AuthState()
    data class SuccessSeller(val uid: String, val name: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {
    private val repo = AuthRepository()

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state

    fun signUp(email: String, password: String, name: String,
               phone: String, role: String, location: String) = viewModelScope.launch {
        _state.value = AuthState.Loading
        try {
            val uid = repo.signUp(email, password, name, phone, role, location)
            _state.value = if (role == "seller")
                AuthState.SuccessSeller(uid, name)
            else
                AuthState.SuccessBuyer(uid, name, location)
        } catch (e: Exception) {
            _state.value = AuthState.Error(e.message ?: "Sign up failed")
        }
    }

    fun signIn(email: String, password: String) = viewModelScope.launch {
        _state.value = AuthState.Loading
        try {
            val role = repo.signIn(email, password)
            val uid  = repo.currentUserId ?: ""
            val user = repo.getUser(uid)
            val name = user?.name ?: ""
            val loc  = user?.location ?: ""
            _state.value = if (role == "seller")
                AuthState.SuccessSeller(uid, name)
            else
                AuthState.SuccessBuyer(uid, name, loc)
        } catch (e: Exception) {
            _state.value = AuthState.Error(e.message ?: "Sign in failed")
        }
    }

    fun checkSession() = viewModelScope.launch {
        if (!repo.isLoggedIn()) { _state.value = AuthState.Idle; return@launch }
        try {
            val uid  = repo.currentUserId ?: ""
            val user = repo.getUser(uid)
            val role = user?.role ?: repo.getCurrentUserRole() ?: "buyer"
            val name = user?.name ?: ""
            val loc  = user?.location ?: ""
            _state.value = if (role == "seller")
                AuthState.SuccessSeller(uid, name)
            else
                AuthState.SuccessBuyer(uid, name, loc)
        } catch (e: Exception) {
            _state.value = AuthState.Idle
        }
    }

    fun signOut() { repo.signOut(); _state.value = AuthState.Idle }
    fun reset()   { _state.value = AuthState.Idle }

    // ── Address management ────────────────────────────────────────────────────

    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    val addresses: StateFlow<List<Address>> = _addresses

    fun loadAddresses(uid: String) = viewModelScope.launch {
        _addresses.value = repo.getAddresses(uid)
    }

    fun saveAddress(uid: String, label: String, fullAddress: String, isDefault: Boolean,
                    onDone: () -> Unit = {}) = viewModelScope.launch {
        repo.saveAddress(uid, label, fullAddress, isDefault)
        _addresses.value = repo.getAddresses(uid)
        onDone()
    }

    fun deleteAddress(uid: String, addressId: String) = viewModelScope.launch {
        repo.deleteAddress(uid, addressId)
        _addresses.value = repo.getAddresses(uid)
    }

    fun setDefaultAddress(uid: String, addressId: String) = viewModelScope.launch {
        repo.setDefaultAddress(uid, addressId)
        _addresses.value = repo.getAddresses(uid)
    }
}
