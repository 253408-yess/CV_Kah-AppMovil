package com.yess.cvkahu.domain.model

data class Appointment(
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
