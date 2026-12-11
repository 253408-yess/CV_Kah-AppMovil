package com.yess.cvkahu.data.mapper

import com.yess.cvkahu.data.dto.PetDto
import com.yess.cvkahu.data.dto.PetWriteDto
import com.yess.cvkahu.domain.model.Pet

fun PetDto.toDomain() = Pet(id, name, species, breed, age, weight, ownerId)

fun Pet.toWriteDto() = PetWriteDto(name, species, breed, age, weight)
