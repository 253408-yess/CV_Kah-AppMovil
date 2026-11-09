package com.yess.cvkahu.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.repository.AppointmentRepository
import com.yess.cvkahu.domain.repository.AuthRepository
import com.yess.cvkahu.domain.repository.PetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface OwnerUiState {
    data object Loading : OwnerUiState
    data class Success(val pets: List<Pet>, val appointments: List<Appointment>) : OwnerUiState
    data class Error(val message: String) : OwnerUiState
}

class CitasDuenioViewModel(
    private val petRepository: PetRepository,
    private val appointmentRepository: AppointmentRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<OwnerUiState>(OwnerUiState.Loading)
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.value = OwnerUiState.Loading
            val petsResult = petRepository.getPets()
            val apptsResult = appointmentRepository.getAppointments()

            if (petsResult.isSuccess && apptsResult.isSuccess) {
                _uiState.value = OwnerUiState.Success(
                    pets = petsResult.getOrDefault(emptyList()),
                    appointments = apptsResult.getOrDefault(emptyList())
                )
            } else {
                val errorMsg = petsResult.exceptionOrNull()?.localizedMessage ?: apptsResult.exceptionOrNull()?.localizedMessage ?: "Error al cargar datos"
                _uiState.value = OwnerUiState.Error(errorMsg)
            }
        }
    }

    fun addPet(name: String, species: String, breed: String?, age: Int, weight: Double?) {
        viewModelScope.launch {
            val newPet = Pet(
                id = System.currentTimeMillis().toString(),
                name = name,
                species = species,
                breed = breed,
                age = age,
                weight = weight,
                ownerId = "current_owner"
            )
            petRepository.createPet(newPet)
            loadData()
        }
    }

    fun addAppointment(petId: String, petName: String, dateTime: String, reason: String) {
        viewModelScope.launch {
            val newAppt = Appointment(
                id = System.currentTimeMillis().toString(),
                petId = petId,
                petName = petName,
                ownerId = "current_owner",
                ownerName = "Dueño Actual",
                dateTime = dateTime,
                reason = reason,
                status = "ESPERANDO"
            )
            appointmentRepository.createAppointment(newAppt)
            loadData()
        }
    }
}
