package com.yess.cvkahu.data.mapper

import com.yess.cvkahu.data.dto.AppointmentDto
import com.yess.cvkahu.domain.model.Appointment

fun AppointmentDto.toDomain() = Appointment(
    id, petId, petName, ownerId, ownerName, dateTime, reason, status,
    date, time, isUrgent, costEstimate
)
