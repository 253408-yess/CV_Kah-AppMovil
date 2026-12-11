package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.Pet

interface PetRepository {
    suspend fun getPets(): Result<List<Pet>>
    suspend fun createPet(name: String, species: String, breed: String, age: Int, weight: Double): Result<Pet>
    suspend fun updatePet(pet: Pet): Result<Pet>
    suspend fun deletePet(id: String): Result<Unit>
}
