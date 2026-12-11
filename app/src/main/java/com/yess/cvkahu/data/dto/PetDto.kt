package com.yess.cvkahu.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class PetDto(
    val id: String,
    val ownerId: String,
    val name: String,
    val species: String,
    val breed: String,
    val age: Int,
    val weight: Double
)

// Express assigns identity and ownership; forms only send editable fields.
@Serializable
data class PetWriteDto(val name: String, val species: String, val breed: String, val age: Int, val weight: Double)
