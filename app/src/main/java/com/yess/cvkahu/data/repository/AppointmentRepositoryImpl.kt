package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.api.apiResult
import com.yess.cvkahu.data.api.requireSuccess
import com.yess.cvkahu.data.dto.AppointmentWriteDto
import com.yess.cvkahu.data.dto.AppointmentStatusDto
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.repository.AppointmentRepository

class AppointmentRepositoryImpl(private val apiService: KahuApiService) : AppointmentRepository {
    override suspend fun getAppointments(): Result<List<Appointment>> = apiResult {
        apiService.getAppointments().map { it.toDomain() }
    }

    override suspend fun createAppointment(petId: String, dateTime: String, reason: String): Result<Appointment> = apiResult {
        apiService.createAppointment(AppointmentWriteDto(petId, dateTime, reason)).toDomain()
    }

    override suspend fun updateAppointment(id: String, petId: String, dateTime: String, reason: String): Result<Appointment> = apiResult {
        apiService.updateAppointment(id, AppointmentWriteDto(petId, dateTime, reason)).toDomain()
    }

    override suspend fun updateAppointmentStatus(id: String, status: String): Result<Appointment> = apiResult {
        apiService.updateAppointmentStatus(id, AppointmentStatusDto(status)).toDomain()
    }

    override suspend fun deleteAppointment(id: String): Result<Unit> = apiResult {
        apiService.deleteAppointment(id).requireSuccess()
    }
}
