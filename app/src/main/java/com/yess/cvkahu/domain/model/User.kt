package com.yess.cvkahu.domain.model

data class User(val id: String, val name: String, val email: String, val role: String)

object UserRoles {
    const val OWNER = "DUEÑO"
    const val VET = "VETERINARIO"
    fun isKnown(role: String) = role == OWNER || role == VET
}
