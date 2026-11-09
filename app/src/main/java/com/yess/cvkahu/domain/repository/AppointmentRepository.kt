package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.Appointment

interface AppointmentRepository {
    suspend fun getAppointments(ownerId: String? = null, vetId: String? = null): Result<List<Appointment>>
    suspend fun createAppointment(appointment: Appointment): Result<Appointment>
}
