package com.yess.cvkahu.data.api

import com.yess.cvkahu.data.dto.AppointmentDto
import com.yess.cvkahu.data.dto.AppointmentWriteDto
import com.yess.cvkahu.data.dto.AppointmentStatusDto
import com.yess.cvkahu.data.dto.PetWriteDto
import com.yess.cvkahu.data.dto.AuthResponseDto
import com.yess.cvkahu.data.dto.LoginRequestDto
import com.yess.cvkahu.data.dto.PetDto
import com.yess.cvkahu.data.dto.RegisterRequestDto
import retrofit2.Response
import retrofit2.http.*

interface KahuApiService {
    @POST("login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @GET("pets")
    suspend fun getPets(): List<PetDto>

    @POST("pets")
    suspend fun createPet(@Body pet: PetWriteDto): PetDto

    @PUT("pets/{id}")
    suspend fun updatePet(@Path("id") id: String, @Body pet: PetWriteDto): PetDto

    @DELETE("pets/{id}")
    suspend fun deletePet(@Path("id") id: String): Response<Unit>

    @GET("appointments")
    suspend fun getAppointments(): List<AppointmentDto>

    @POST("appointments")
    suspend fun createAppointment(@Body appointment: AppointmentWriteDto): AppointmentDto

    @PUT("appointments/{id}")
    suspend fun updateAppointment(@Path("id") id: String, @Body appointment: AppointmentWriteDto): AppointmentDto

    @PUT("appointments/{id}")
    suspend fun updateAppointmentStatus(
        @Path("id") id: String,
        @Body body: AppointmentStatusDto
    ): AppointmentDto

    @DELETE("appointments/{id}")
    suspend fun deleteAppointment(@Path("id") id: String): Response<Unit>
}
