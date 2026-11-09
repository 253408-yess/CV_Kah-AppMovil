package com.yess.cvkahu.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class AppointmentDto(
    val id: String,
    val petId: String,
    val petName: String,
    val ownerId: String,
    val ownerName: String,
    val dateTime: String,
    val reason: String,
    val status: String // "ESPERANDO", "EN_ATENCION", "COMPLETADA", "CANCELADA"
)
