package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.data.mapper.toDto
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.repository.AppointmentRepository

class AppointmentRepositoryImpl(
    private val apiService: KahuApiService
) : AppointmentRepository {

    override suspend fun getAppointments(ownerId: String?, vetId: String?): Result<List<Appointment>> {
        return try {
            val dtos = apiService.getAppointments(ownerId, vetId)
            Result.success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createAppointment(appointment: Appointment): Result<Appointment> {
        return try {
            val dto = apiService.createAppointment(appointment.toDto())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
