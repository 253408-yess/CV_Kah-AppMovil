package com.yess.cvkahu.data.api

import com.yess.cvkahu.data.local.AuthPreferences
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {
    constructor(authPreferences: AuthPreferences) : this({ authPreferences.getAuthToken() })
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val publicRoute = request.method == "POST" &&
            request.url.encodedPath.trimEnd('/') in setOf("/login", "/register")
        val builder = request.newBuilder().removeHeader("Authorization")
        if (!publicRoute) {
            val token = tokenProvider()?.takeIf { it.isNotBlank() }
                ?: throw IOException("Sesión no iniciada o expirada. Inicia sesión nuevamente.")
            builder.header("Authorization", "Bearer $token")
        }
        return chain.proceed(builder.build())
    }
}
