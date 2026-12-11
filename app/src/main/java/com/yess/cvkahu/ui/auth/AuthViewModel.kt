package com.yess.cvkahu.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.User
import com.yess.cvkahu.domain.model.UserRoles
import com.yess.cvkahu.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Success(val user: User) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<AuthUiState>(
        authRepository.getCurrentUser()?.let { AuthUiState.Success(it) } ?: AuthUiState.Idle
    )
    val uiState = _uiState.asStateFlow()
    private var authJob: Job? = null

    fun getToken(): String? = authRepository.getToken()

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) _uiState.value = AuthUiState.Idle
    }

    fun login(email: String, pass: String) {
        if (_uiState.value is AuthUiState.Loading) return
        if (email.isBlank() || pass.isBlank()) {
            _uiState.value = AuthUiState.Error("Escribe tu correo y contraseña.")
            return
        }
        authenticate { authRepository.login(email.trim(), pass) }
    }

    fun register(name: String, email: String, pass: String, role: String) {
        if (_uiState.value is AuthUiState.Loading) return
        if (name.trim().length !in 1..100 ||
            !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim()) ||
            pass.length !in 8..128 || role != UserRoles.OWNER) {
            _uiState.value = AuthUiState.Error("Escribe nombre, correo válido y contraseña de 8 a 128 caracteres.")
            return
        }
        authenticate { authRepository.register(name.trim(), email.trim(), pass, role) }
    }

    private fun authenticate(request: suspend () -> Result<User>) {
        _uiState.value = AuthUiState.Loading
        authJob = viewModelScope.launch {
            request().fold(
                onSuccess = { _uiState.value = AuthUiState.Success(it) },
                onFailure = { _uiState.value = AuthUiState.Error(it.localizedMessage ?: "No se pudo iniciar sesión.") }
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit = {}) {
        authJob?.cancel()
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = AuthUiState.Idle
            onLoggedOut()
        }
    }
}
