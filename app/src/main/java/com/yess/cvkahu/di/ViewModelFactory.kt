package com.yess.cvkahu.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yess.cvkahu.ui.auth.AuthViewModel
import com.yess.cvkahu.ui.owner.CitasDuenioViewModel
import com.yess.cvkahu.ui.vet.CitasVetViewModel

class ViewModelFactory(
    private val appContainer: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(appContainer.authRepository) as T
            }
            modelClass.isAssignableFrom(CitasDuenioViewModel::class.java) -> {
                CitasDuenioViewModel(appContainer.petRepository, appContainer.appointmentRepository, appContainer.authRepository) as T
            }
            modelClass.isAssignableFrom(CitasVetViewModel::class.java) -> {
                CitasVetViewModel(appContainer.appointmentRepository, appContainer.authRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
