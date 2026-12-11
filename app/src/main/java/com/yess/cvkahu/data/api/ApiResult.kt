package com.yess.cvkahu.data.api

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import retrofit2.Response

internal suspend fun <T> apiResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: HttpException) {
    Result.failure(apiError(error.code(), error.response()?.errorBody()?.string()))
} catch (error: SerializationException) {
    Result.failure(IllegalStateException("La respuesta del servidor no coincide con el contrato de KAHÚ.", error))
} catch (error: IOException) {
    Result.failure(IOException("No se pudo conectar con KAHÚ. Comprueba la conexión y reintenta.", error))
} catch (error: Exception) {
    Result.failure(error)
}

internal fun Response<Unit>.requireSuccess() {
    if (!isSuccessful) throw apiError(code(), errorBody()?.string())
}

private fun apiError(code: Int, body: String?): Exception {
    val message = runCatching {
        Json.parseToJsonElement(body.orEmpty()).jsonObject["message"]?.jsonPrimitive?.content
    }.getOrNull()
    val fallback = when (code) {
        401 -> "Sesión expirada o credenciales inválidas. Inicia sesión nuevamente."
        403 -> "No tienes permiso para esta operación."
        404 -> "No se encontró el recurso."
        409 -> "El recurso tiene datos asociados que impiden la operación."
        else -> "No se pudo completar la solicitud."
    }
    return IllegalStateException("${message ?: fallback} (HTTP $code)")
}
