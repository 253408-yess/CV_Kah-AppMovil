package com.yess.cvkahu.data.api

import com.yess.cvkahu.data.dto.AppointmentDto
import com.yess.cvkahu.data.dto.AuthResponse
import com.yess.cvkahu.data.dto.LoginRequest
import com.yess.cvkahu.data.dto.PetDto
import com.yess.cvkahu.data.dto.RegisterRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KahuApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @GET("pets")
    suspend fun getPets(@Query("ownerId") ownerId: String? = null): List<PetDto>

    @POST("pets")
    suspend fun createPet(@Body pet: PetDto): PetDto

    @GET("appointments")
    suspend fun getAppointments(
        @Query("ownerId") ownerId: String? = null,
        @Query("vetId") vetId: String? = null
    ): List<AppointmentDto>

    @POST("appointments")
    suspend fun createAppointment(@Body appointment: AppointmentDto): AppointmentDto
}
