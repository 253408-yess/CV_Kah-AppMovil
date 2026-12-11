package com.yess.cvkahu.data.repository

import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.api.apiResult
import com.yess.cvkahu.data.dto.AuthResponseDto
import com.yess.cvkahu.data.dto.LoginRequestDto
import com.yess.cvkahu.data.dto.RegisterRequestDto
import com.yess.cvkahu.data.local.AuthPreferences
import com.yess.cvkahu.data.local.isTokenCurrent
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.domain.model.User
import com.yess.cvkahu.domain.model.UserRoles
import com.yess.cvkahu.domain.repository.AuthRepository

class AuthRepositoryImpl(
    private val apiService: KahuApiService,
    private val authPreferences: AuthPreferences
) : AuthRepository {
    override suspend fun login(email: String, pass: String): Result<User> = apiResult {
        saveSession(apiService.login(LoginRequestDto(email.trim(), pass)))
    }

    override suspend fun register(name: String, email: String, pass: String, role: String): Result<User> = apiResult {
        saveSession(apiService.register(RegisterRequestDto(name.trim(), email.trim(), pass, role)))
    }

    private fun saveSession(response: AuthResponseDto): User {
        require(isTokenCurrent(response.token)) { "El servidor no devolvió una sesión válida." }
        val user = response.user.toDomain()
        require(user.id.isNotBlank() && user.name.isNotBlank() && user.email.isNotBlank() && UserRoles.isKnown(user.role)) {
            "El servidor devolvió un usuario o rol inválido."
        }
        authPreferences.saveSession(response.token, user)
        return user
    }

    override fun getCurrentUser(): User? = authPreferences.getUser()?.takeIf { UserRoles.isKnown(it.role) }
    override fun getToken(): String? = authPreferences.getAuthToken()
    override fun getUserRole(): String? = authPreferences.getUserRole()
    override suspend fun logout() = authPreferences.clearSession()
}
