package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.dto.LoginRequest
import com.yess.cvkahu.data.dto.RegisterRequest
import com.yess.cvkahu.data.local.AuthPreferences
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.domain.model.User
import com.yess.cvkahu.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow

class AuthRepositoryImpl(
    private val apiService: KahuApiService,
    private val authPreferences: AuthPreferences
) : AuthRepository {

    override val tokenFlow: Flow<String?> = authPreferences.tokenFlow
    override val userRoleFlow: Flow<String?> = authPreferences.userRoleFlow

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val response = apiService.login(LoginRequest(email, password))
            authPreferences.saveToken(response.token)
            authPreferences.saveUserRole(response.user.role)
            Result.success(response.user.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(name: String, email: String, password: String, role: String): Result<User> {
        return try {
            val response = apiService.register(RegisterRequest(name, email, password, role))
            authPreferences.saveToken(response.token)
            authPreferences.saveUserRole(response.user.role)
            Result.success(response.user.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        authPreferences.clearAuth()
    }
}
