package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.Appointment

interface AppointmentRepository {
    suspend fun getAppointments(): Result<List<Appointment>>
    suspend fun createAppointment(petId: String, dateTime: String, reason: String): Result<Appointment>
    suspend fun updateAppointment(id: String, petId: String, dateTime: String, reason: String): Result<Appointment>
    suspend fun updateAppointmentStatus(id: String, status: String): Result<Appointment>
    suspend fun deleteAppointment(id: String): Result<Unit>
}
