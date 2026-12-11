package com.yess.cvkahu.di

import android.content.Context
import com.yess.cvkahu.BuildConfig
import com.yess.cvkahu.data.api.AuthInterceptor
import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.local.AuthPreferences
import com.yess.cvkahu.data.repository.AppointmentRepositoryImpl
import com.yess.cvkahu.data.repository.AuthRepositoryImpl
import com.yess.cvkahu.data.repository.PetRepositoryImpl
import com.yess.cvkahu.domain.repository.AppointmentRepository
import com.yess.cvkahu.domain.repository.AuthRepository
import com.yess.cvkahu.domain.repository.PetRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val authPreferences: AuthPreferences = AuthPreferences(context)

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
        }
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(authPreferences))
            .addInterceptor(logging)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    val kahuApiService: KahuApiService by lazy {
        retrofit.create(KahuApiService::class.java)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(kahuApiService, authPreferences)
    }

    val petRepository: PetRepository by lazy {
        PetRepositoryImpl(kahuApiService)
    }

    val appointmentRepository: AppointmentRepository by lazy {
        AppointmentRepositoryImpl(kahuApiService)
    }
}
