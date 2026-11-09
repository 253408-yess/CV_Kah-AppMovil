package com.yess.cvkahu.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class PetDto(
    val id: String,
    val name: String,
    val species: String,
    val breed: String?,
    val age: Int,
    val weight: Double?,
    val ownerId: String
)
