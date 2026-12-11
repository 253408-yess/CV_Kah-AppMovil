package com.yess.cvkahu.ui.vet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.model.UserRoles
import com.yess.cvkahu.domain.repository.AppointmentRepository
import com.yess.cvkahu.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface VetUiState {
    data object Loading : VetUiState
    data class Success(val appointments: List<Appointment>) : VetUiState
    data class Error(val message: String) : VetUiState
}

class CitasVetViewModel(
    private val appointmentRepository: AppointmentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<VetUiState>(VetUiState.Loading)
    val uiState = _uiState.asStateFlow()
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage = _actionMessage.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private var loadJob: Job? = null

    private fun hasSession() = !authRepository.getToken().isNullOrBlank() &&
        authRepository.getUserRole() == UserRoles.VET

    fun loadAppointments(force: Boolean = false) {
        if (loadJob?.isActive == true || _isSaving.value) return
        if (!force && _uiState.value is VetUiState.Success) return
        loadJob = viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        if (!hasSession()) {
            _uiState.value = VetUiState.Error("Sesión no iniciada o expirada. Inicia sesión nuevamente.")
            return
        }
        val token = authRepository.getToken()
        _uiState.value = VetUiState.Loading
        val result = appointmentRepository.getAppointments()
        if (authRepository.getToken() != token) return
        _uiState.value = result.fold(
            onSuccess = { VetUiState.Success(it) },
            onFailure = { VetUiState.Error(it.localizedMessage ?: "No se pudieron cargar las citas.") }
        )
    }

    fun clearActionMessage() { _actionMessage.value = null }

    fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
        if (_isSaving.value || appointmentId.isBlank()) return
        if (!hasSession()) {
            _actionMessage.value = "Sesión no iniciada o expirada. Inicia sesión nuevamente."
            return
        }
        if (newStatus !in listOf("Esperando", "En Atención")) {
            _actionMessage.value = "El estado de la cita no es válido."
            return
        }
        _isSaving.value = true
        viewModelScope.launch {
            try {
                loadJob?.cancelAndJoin()
                val token = authRepository.getToken()
                val result = appointmentRepository.updateAppointmentStatus(appointmentId, newStatus)
                if (authRepository.getToken() != token) return@launch
                if (result.isSuccess) {
                    _actionMessage.value = "Estado actualizado con éxito"
                    refresh()
                } else {
                    _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el estado."
                }
            } finally { _isSaving.value = false }
        }
    }
}
