package com.yess.cvkahu.domain.repository

import com.yess.cvkahu.domain.model.User

interface AuthRepository {
    suspend fun login(email: String, pass: String): Result<User>
    suspend fun register(name: String, email: String, pass: String, role: String): Result<User>
    fun getToken(): String?
    fun getUserRole(): String?
    fun getCurrentUser(): User?
    suspend fun logout()
}
