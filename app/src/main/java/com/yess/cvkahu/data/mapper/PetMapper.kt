package com.yess.cvkahu.data.mapper

import com.yess.cvkahu.data.dto.PetDto
import com.yess.cvkahu.domain.model.Pet

fun PetDto.toDomain(): Pet {
    return Pet(
        id = id,
        name = name,
        species = species,
        breed = breed,
        age = age,
        weight = weight,
        ownerId = ownerId
    )
}

fun Pet.toDto(): PetDto {
    return PetDto(
        id = id,
        name = name,
        species = species,
        breed = breed,
        age = age,
        weight = weight,
        ownerId = ownerId
    )
}
