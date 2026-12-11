package com.yess.cvkahu.data.local

import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Expiration is checked locally only to avoid stale requests; Express verifies the signature.
internal fun isTokenCurrent(token: String, nowSeconds: Long = System.currentTimeMillis() / 1000): Boolean =
    runCatching {
        val parts = token.split('.')
        require(parts.size == 3 && parts.all { it.isNotBlank() })
        val payload = String(Base64.getUrlDecoder().decode(parts[1]), Charsets.UTF_8)
        val expiration = Json.parseToJsonElement(payload).jsonObject["exp"]?.jsonPrimitive?.content?.toLongOrNull()
        expiration != null && expiration > nowSeconds
    }.getOrDefault(false)
