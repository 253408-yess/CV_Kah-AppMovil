package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val tokenFlow: Flow<String?>
    val userRoleFlow: Flow<String?>

    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(name: String, email: String, password: String, role: String): Result<User>
    suspend fun logout()
}
