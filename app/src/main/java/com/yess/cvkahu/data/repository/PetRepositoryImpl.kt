package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.api.apiResult
import com.yess.cvkahu.data.api.requireSuccess
import com.yess.cvkahu.data.dto.PetWriteDto
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.data.mapper.toWriteDto
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.repository.PetRepository

class PetRepositoryImpl(private val apiService: KahuApiService) : PetRepository {
    override suspend fun getPets(): Result<List<Pet>> = apiResult {
        apiService.getPets().map { it.toDomain() }
    }

    override suspend fun createPet(name: String, species: String, breed: String, age: Int, weight: Double): Result<Pet> = apiResult {
        apiService.createPet(PetWriteDto(name, species, breed, age, weight)).toDomain()
    }

    override suspend fun updatePet(pet: Pet): Result<Pet> = apiResult {
        apiService.updatePet(pet.id, pet.toWriteDto()).toDomain()
    }

    override suspend fun deletePet(id: String): Result<Unit> = apiResult {
        apiService.deletePet(id).requireSuccess()
    }
}
