package com.yess.cvkahu.data.mapper

import com.yess.cvkahu.data.dto.AppointmentDto
import com.yess.cvkahu.domain.model.Appointment

fun AppointmentDto.toDomain(): Appointment {
    return Appointment(
        id = id,
        petId = petId,
        petName = petName,
        ownerId = ownerId,
        ownerName = ownerName,
        dateTime = dateTime,
        reason = reason,
        status = status
    )
}

fun Appointment.toDto(): AppointmentDto {
    return AppointmentDto(
        id = id,
        petId = petId,
        petName = petName,
        ownerId = ownerId,
        ownerName = ownerName,
        dateTime = dateTime,
        reason = reason,
        status = status
    )
}
