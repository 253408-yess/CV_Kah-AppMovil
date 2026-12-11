package com.yess.cvkahu.data.dto

import kotlinx.serialization.Serializable

// Exact GET /appointments contract. Missing references must fail, never be invented.
@Serializable
data class AppointmentDto(
    val id: String,
    val petId: String,
    val petName: String,
    val ownerId: String,
    val ownerName: String,
    val dateTime: String,
    val reason: String,
    val status: String,
    val date: String,
    val time: String,
    val isUrgent: Boolean,
    val costEstimate: Double
)

@Serializable
data class AppointmentWriteDto(val petId: String, val dateTime: String, val reason: String)

@Serializable
data class AppointmentStatusDto(val status: String)
