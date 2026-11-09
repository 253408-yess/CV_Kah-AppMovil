package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.Pet

interface PetRepository {
    suspend fun getPets(ownerId: String? = null): Result<List<Pet>>
    suspend fun createPet(pet: Pet): Result<Pet>
}
