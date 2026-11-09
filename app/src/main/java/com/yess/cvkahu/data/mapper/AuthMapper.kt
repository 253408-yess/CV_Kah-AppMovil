package com.yess.cvkahu.data.mapper

import com.yess.cvkahu.data.dto.UserDto
import com.yess.cvkahu.domain.model.User

fun UserDto.toDomain(): User {
    return User(
        id = id,
        name = name,
        email = email,
        role = role
    )
}

fun User.toDto(): UserDto {
    return UserDto(
        id = id,
        name = name,
        email = email,
        role = role
    )
}
