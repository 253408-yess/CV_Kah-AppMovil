package com.yess.cvkahu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.model.User
import com.yess.cvkahu.domain.repository.AppointmentRepository
import com.yess.cvkahu.domain.repository.AuthRepository
import com.yess.cvkahu.domain.repository.PetRepository
import com.yess.cvkahu.ui.auth.AuthUiState
import com.yess.cvkahu.ui.auth.AuthViewModel
import com.yess.cvkahu.ui.owner.CitasDuenioViewModel
import com.yess.cvkahu.ui.owner.OwnerUiState
import com.yess.cvkahu.ui.vet.CitasVetViewModel
import com.yess.cvkahu.ui.vet.VetUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val created = mutableListOf<ViewModel>()
    private val auth = TestAuth()
    private val pets = TestPets()
    private val appointments = TestAppointments()

    @Before fun prepare() { Dispatchers.setMain(dispatcher) }
    @After fun cleanup() {
        created.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }
    private fun owner() = CitasDuenioViewModel(pets, appointments, auth).also { created += it }
    private fun vet() = CitasVetViewModel(appointments, auth).also { created += it }

    @Test fun protectedViewModelsDoNotLoadOnConstructionOrWithoutSession() = runTest {
        auth.sessionToken = null
        val owner = owner()
        val vet = vet()
        advanceUntilIdle()
        assertEquals(0, pets.reads)
        assertEquals(0, appointments.reads)
        owner.loadData()
        vet.loadAppointments()
        advanceUntilIdle()
        assertTrue(owner.uiState.value is OwnerUiState.Error)
        assertTrue(vet.uiState.value is VetUiState.Error)
        assertEquals(0, pets.reads)
        assertEquals(0, appointments.reads)
    }

    @Test fun petsStayVisibleWhenAppointmentsFailAndRetryRecovers() = runTest {
        appointments.failure = IllegalStateException("HTTP 500: citas incompletas")
        val owner = owner()
        owner.loadData()
        advanceUntilIdle()
        val partial = owner.uiState.value as OwnerUiState.Success
        assertEquals(pets.items, partial.pets)
        assertTrue(partial.appointmentsError!!.contains("500"))
        assertFalse(partial.appointmentsLoading)
        appointments.failure = null
        owner.loadData(force = true)
        advanceUntilIdle()
        assertNull((owner.uiState.value as OwnerUiState.Success).appointmentsError)
    }

    @Test fun petsArePublishedBeforeAppointmentsFinish() = runTest {
        val pending = CompletableDeferred<Unit>()
        appointments.waitFor = pending
        val owner = owner()
        owner.loadData()
        runCurrent()
        val partial = owner.uiState.value as OwnerUiState.Success
        assertEquals(pets.items, partial.pets)
        assertTrue(partial.appointmentsLoading)
        pending.complete(Unit)
        advanceUntilIdle()
        assertFalse((owner.uiState.value as OwnerUiState.Success).appointmentsLoading)
    }

    @Test fun repeatedLoadsAndSaveClicksDoNotDuplicateRequests() = runTest {
        val owner = owner()
        owner.loadData()
        owner.loadData()
        advanceUntilIdle()
        assertEquals(1, pets.reads)
        assertEquals(1, appointments.reads)
        owner.loadData()
        advanceUntilIdle()
        assertEquals(1, pets.reads)
        owner.addPet("Kira", "Gato", "Calico", 2, 6.5)
        owner.addPet("Kira", "Gato", "Calico", 2, 6.5)
        advanceUntilIdle()
        assertEquals(1, pets.writes)
        assertEquals(2, pets.reads)
        assertFalse(owner.isSaving.value)
    }

    @Test fun failedMutationKeepsDialogOpenAndReportsServerMessage() = runTest {
        pets.writeFailure = IllegalStateException("HTTP 409: citas asociadas")
        val owner = owner()
        owner.loadData()
        advanceUntilIdle()
        var closed = false
        owner.addPet("Kira", "Gato", "Calico", 2, 6.5) { closed = true }
        advanceUntilIdle()
        assertFalse(closed)
        assertTrue(owner.actionMessage.value!!.contains("409"))
        assertTrue(owner.uiState.value is OwnerUiState.Success)
        assertEquals(1, pets.reads)
    }

    @Test fun invalidPetAndAppointmentNeverReachRepository() = runTest {
        val owner = owner()
        owner.addPet("Kira", "Gato", "", -1, -1.0)
        owner.addAppointment("", "invalid", "")
        advanceUntilIdle()
        assertEquals(0, pets.writes)
        assertEquals(0, appointments.writes)
    }

    @Test fun wrongRoleAndLoggedOutMutationsAreBlocked() = runTest {
        auth.role = "VETERINARIO"
        val owner = owner()
        owner.addPet("Kira", "Gato", "Calico", 2, 6.5)
        auth.sessionToken = null
        owner.cancelAppointment("c1")
        advanceUntilIdle()
        assertEquals(0, pets.writes)
        assertEquals(0, appointments.writes)
    }

    @Test fun vetLoadsAndReportsFailedStateChangeWithoutDiscardingList() = runTest {
        auth.role = "VETERINARIO"
        val vet = vet()
        vet.loadAppointments()
        advanceUntilIdle()
        assertTrue(vet.uiState.value is VetUiState.Success)
        appointments.failure = IllegalStateException("HTTP 403")
        vet.updateAppointmentStatus("c1", "En Atención")
        advanceUntilIdle()
        assertTrue(vet.actionMessage.value!!.contains("403"))
        assertTrue(vet.uiState.value is VetUiState.Success)
        assertEquals(1, appointments.reads)
        assertFalse(vet.isSaving.value)
    }

    @Test fun vetRejectsUnknownStatusAndRefreshesAfterSuccess() = runTest {
        auth.role = "VETERINARIO"
        val vet = vet()
        vet.loadAppointments()
        advanceUntilIdle()
        vet.updateAppointmentStatus("c1", "COMPLETADA")
        advanceUntilIdle()
        assertEquals(0, appointments.writes)
        vet.updateAppointmentStatus("c1", "En Atención")
        advanceUntilIdle()
        assertEquals(1, appointments.writes)
        assertEquals(2, appointments.reads)
    }

    @Test fun obsoleteSessionCannotPublishPendingResponse() = runTest {
        val pending = CompletableDeferred<Unit>()
        appointments.waitFor = pending
        val owner = owner()
        owner.loadData()
        runCurrent()
        auth.sessionToken = "different-session"
        pending.complete(Unit)
        advanceUntilIdle()
        assertTrue((owner.uiState.value as OwnerUiState.Success).appointmentsLoading)
        // Navigation scopes and disposes this ViewModel when the session changes.
    }

    @Test fun authAvoidsDuplicateRequestsAndLogoutClearsSessionBeforeCallback() = runTest {
        auth.sessionToken = null
        val vm = AuthViewModel(auth).also { created += it }
        vm.login("owner@example.test", "password")
        vm.login("owner@example.test", "password")
        advanceUntilIdle()
        assertEquals(1, auth.logins)
        assertTrue(vm.uiState.value is AuthUiState.Success)
        var callback = false
        vm.logout {
            assertNull(auth.sessionToken)
            assertTrue(vm.uiState.value is AuthUiState.Idle)
            callback = true
        }
        advanceUntilIdle()
        assertTrue(callback)
    }

    private class TestAuth : AuthRepository {
        var sessionToken: String? = "unit-session"
        var role = "DUEÑO"
        var logins = 0
        override suspend fun login(email: String, pass: String): Result<User> {
            logins++
            sessionToken = "unit-session"
            return Result.success(User("u1", "Prueba", email, role))
        }
        override suspend fun register(name: String, email: String, pass: String, role: String) =
            Result.success(User("u1", name, email, role))
        override fun getToken() = sessionToken
        override fun getUserRole() = role
        override fun getCurrentUser() = sessionToken?.let { User("u1", "Prueba", "owner@example.test", role) }
        override suspend fun logout() { sessionToken = null }
    }

    private class TestPets : PetRepository {
        var reads = 0
        var writes = 0
        var writeFailure: Exception? = null
        val items = listOf(Pet("p1", "Kira", "Gato", "Calico", 2, 6.5, "u1"))
        override suspend fun getPets(): Result<List<Pet>> { reads++; return Result.success(items) }
        override suspend fun createPet(name: String, species: String, breed: String, age: Int, weight: Double): Result<Pet> {
            writes++
            return writeFailure?.let { Result.failure(it) } ?: Result.success(items.first())
        }
        override suspend fun updatePet(pet: Pet): Result<Pet> { writes++; return Result.success(pet) }
        override suspend fun deletePet(id: String): Result<Unit> { writes++; return Result.success(Unit) }
    }

    private class TestAppointments : AppointmentRepository {
        var reads = 0
        var writes = 0
        var failure: Exception? = null
        var waitFor: CompletableDeferred<Unit>? = null
        val appointment = Appointment("c1", "p1", "Kira", "u1", "Prueba", "2030-01-02 10:00",
            "Consulta", "Esperando", "2030-01-02", "10:00", false, 0.0)
        override suspend fun getAppointments(): Result<List<Appointment>> {
            reads++
            waitFor?.await()
            return failure?.let { Result.failure(it) } ?: Result.success(listOf(appointment))
        }
        private fun write(): Result<Appointment> {
            writes++
            return failure?.let { Result.failure(it) } ?: Result.success(appointment)
        }
        override suspend fun createAppointment(petId: String, dateTime: String, reason: String) = write()
        override suspend fun updateAppointment(id: String, petId: String, dateTime: String, reason: String) = write()
        override suspend fun updateAppointmentStatus(id: String, status: String) = write()
        override suspend fun deleteAppointment(id: String): Result<Unit> { writes++; return Result.success(Unit) }
    }
}
