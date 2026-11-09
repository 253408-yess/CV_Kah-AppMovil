package com.yess.cvkahu.ui.vet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.repository.AppointmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface VetUiState {
    data object Loading : VetUiState
    data class Success(val appointments: List<Appointment>) : VetUiState
    data class Error(val message: String) : VetUiState
}

class CitasVetViewModel(
    private val appointmentRepository: AppointmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<VetUiState>(VetUiState.Loading)
    val uiState: StateFlow<VetUiState> = _uiState.asStateFlow()

    init {
        loadAppointments()
    }

    fun loadAppointments() {
        viewModelScope.launch {
            _uiState.value = VetUiState.Loading
            val result = appointmentRepository.getAppointments(vetId = "current_vet")
            result.fold(
                onSuccess = { appts -> _uiState.value = VetUiState.Success(appts) },
                onFailure = { err -> _uiState.value = VetUiState.Error(err.localizedMessage ?: "Error al cargar citas de veterinaria") }
            )
        }
    }

    fun updateAppointmentStatus(appointmentId: String, newStatus: String) {
        viewModelScope.launch {
            // Lógica para actualizar estado de la cita en veterinaria
            loadAppointments()
        }
    }
}
