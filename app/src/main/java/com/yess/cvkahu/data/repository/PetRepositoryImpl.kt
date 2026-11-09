package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.data.mapper.toDto
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.repository.PetRepository

class PetRepositoryImpl(
    private val apiService: KahuApiService
) : PetRepository {

    override suspend fun getPets(ownerId: String?): Result<List<Pet>> {
        return try {
            val dtos = apiService.getPets(ownerId)
            Result.success(dtos.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createPet(pet: Pet): Result<Pet> {
        return try {
            val dto = apiService.createPet(pet.toDto())
            Result.success(dto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
