package com.yess.cvkahu.data.local

import android.content.Context
import com.yess.cvkahu.domain.model.User

class AuthPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("kahu_auth_prefs", Context.MODE_PRIVATE)

    fun saveSession(token: String, user: User) {
        prefs.edit()
            .putString("jwt_token", token)
            .putString("user_role", user.role)
            .putString("user_id", user.id)
            .putString("user_name", user.name)
            .putString("user_email", user.email)
            .apply()
    }

    fun getAuthToken(): String? = prefs.getString("jwt_token", null)?.takeIf { isTokenCurrent(it) }

    fun getUserRole(): String? = prefs.getString("user_role", null)

    fun getUser(): User? {
        if (getAuthToken() == null) return null
        return User(
            prefs.getString("user_id", null) ?: return null,
            prefs.getString("user_name", null) ?: return null,
            prefs.getString("user_email", null) ?: return null,
            getUserRole() ?: return null
        )
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
