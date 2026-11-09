package com.yess.cvkahu.domain.model

data class Pet(
    val id: String,
    val name: String,
    val species: String,
    val breed: String?,
    val age: Int,
    val weight: Double?,
    val ownerId: String
)
