package com.yess.cvkahu.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.model.UserRoles
import com.yess.cvkahu.domain.model.validateAppointment
import com.yess.cvkahu.domain.model.validatePet
import com.yess.cvkahu.domain.repository.AppointmentRepository
import com.yess.cvkahu.domain.repository.AuthRepository
import com.yess.cvkahu.domain.repository.PetRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface OwnerUiState {
    data object Loading : OwnerUiState
    data class Success(
        val pets: List<Pet>,
        val appointments: List<Appointment>,
        val appointmentsError: String? = null,
        val appointmentsLoading: Boolean = false
    ) : OwnerUiState
    data class Error(val message: String) : OwnerUiState
}

class CitasDuenioViewModel(
    private val petRepository: PetRepository,
    private val appointmentRepository: AppointmentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<OwnerUiState>(OwnerUiState.Loading)
    val uiState = _uiState.asStateFlow()
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage = _actionMessage.asStateFlow()
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()
    private var loadJob: Job? = null

    fun loadData(force: Boolean = false) {
        if (loadJob?.isActive == true || _isSaving.value) return
        if (!force && _uiState.value is OwnerUiState.Success) return
        loadJob = viewModelScope.launch { refresh() }
    }

    private fun hasSession() = !authRepository.getToken().isNullOrBlank() &&
        authRepository.getUserRole() == UserRoles.OWNER

    private suspend fun refresh() = coroutineScope {
        if (!hasSession()) {
            _uiState.value = OwnerUiState.Error("Sesión no iniciada o expirada. Inicia sesión nuevamente.")
            return@coroutineScope
        }
        val sessionToken = authRepository.getToken()
        _uiState.value = OwnerUiState.Loading
        val petsRequest = async { petRepository.getPets() }
        val appointmentsRequest = async { appointmentRepository.getAppointments() }
        val petsResult = petsRequest.await()
        if (authRepository.getToken() != sessionToken) return@coroutineScope
        if (petsResult.isFailure) {
            appointmentsRequest.cancel()
            _uiState.value = OwnerUiState.Error(petsResult.exceptionOrNull()?.localizedMessage ?: "No se pudieron cargar las mascotas.")
            return@coroutineScope
        }
        val pets = petsResult.getOrThrow()
        // Show pets as soon as they arrive, independently of the appointment request.
        _uiState.value = OwnerUiState.Success(pets, emptyList(), appointmentsLoading = true)
        val appointmentsResult = appointmentsRequest.await()
        if (authRepository.getToken() != sessionToken) return@coroutineScope
        _uiState.value = OwnerUiState.Success(
            pets, appointmentsResult.getOrDefault(emptyList()),
            appointmentsError = appointmentsResult.exceptionOrNull()?.localizedMessage
        )
    }

    fun clearActionMessage() { _actionMessage.value = null }

    private fun action(message: String, onSuccess: () -> Unit = {}, request: suspend () -> Result<*>) {
        if (_isSaving.value) return
        if (!hasSession()) {
            _actionMessage.value = "Sesión no iniciada o expirada. Inicia sesión nuevamente."
            return
        }
        _isSaving.value = true
        viewModelScope.launch {
            try {
                loadJob?.cancelAndJoin()
                val sessionToken = authRepository.getToken()
                val result = request()
                if (authRepository.getToken() != sessionToken) return@launch
                if (result.isSuccess) {
                    onSuccess()
                    _actionMessage.value = message
                    refresh()
                } else {
                    _actionMessage.value = result.exceptionOrNull()?.localizedMessage ?: "No se pudo completar la operación."
                }
            } finally { _isSaving.value = false }
        }
    }

    fun addPet(name: String, species: String, breed: String, age: Int, weight: Double, onSuccess: () -> Unit = {}) {
        validatePet(name, species, breed, age, weight)?.let { _actionMessage.value = it; return }
        action("Mascota creada con éxito", onSuccess) {
            petRepository.createPet(name.trim(), species.trim(), breed.trim(), age, weight)
        }
    }

    fun updatePet(pet: Pet, onSuccess: () -> Unit = {}) {
        validatePet(pet.name, pet.species, pet.breed, pet.age, pet.weight)?.let { _actionMessage.value = it; return }
        action("Mascota actualizada con éxito", onSuccess) {
            petRepository.updatePet(pet.copy(name = pet.name.trim(), species = pet.species.trim(), breed = pet.breed.trim()))
        }
    }

    fun deletePet(id: String) {
        if (id.isBlank()) return
        action("Mascota eliminada con éxito") { petRepository.deletePet(id) }
    }

    fun addAppointment(petId: String, dateTime: String, reason: String, onSuccess: () -> Unit = {}) {
        validateAppointment(petId, dateTime, reason)?.let { _actionMessage.value = it; return }
        action("Cita creada con éxito", onSuccess) {
            appointmentRepository.createAppointment(petId, dateTime.trim(), reason.trim())
        }
    }

    fun updateAppointment(id: String, petId: String, dateTime: String, reason: String, onSuccess: () -> Unit = {}) {
        validateAppointment(petId, dateTime, reason)?.let { _actionMessage.value = it; return }
        if (id.isBlank()) return
        action("Cita actualizada con éxito", onSuccess) {
            appointmentRepository.updateAppointment(id, petId, dateTime.trim(), reason.trim())
        }
    }

    fun cancelAppointment(id: String) {
        if (id.isBlank()) return
        action("Cita cancelada con éxito") { appointmentRepository.deleteAppointment(id) }
    }
}
