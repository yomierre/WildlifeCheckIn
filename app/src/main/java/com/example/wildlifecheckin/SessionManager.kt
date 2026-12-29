package com.example.wildlifecheckin

import android.content.Context

enum class UserRole { RESEARCHER, ADMIN }

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("wildlife_session", Context.MODE_PRIVATE)

    fun saveSession(name: String, passport: String, role: UserRole, token: String) {
        val cleanPassport = passport.trim().uppercase()
        val masked = if (cleanPassport.length >= 4) "****${cleanPassport.takeLast(4)}" else "****"
        prefs.edit()
            .putString("name", name.trim())
            .putString("passport_masked", masked)
            .putString("role", role.name)
            .putString("token", token)
            .apply()
    }

    fun getToken(): String? = prefs.getString("token", null)

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank()
    fun getName(): String = prefs.getString("name", "") ?: ""
    fun getPassportMasked(): String = prefs.getString("passport_masked", "") ?: ""
    fun getRole(): UserRole = runCatching {
        UserRole.valueOf(prefs.getString("role", UserRole.RESEARCHER.name) ?: UserRole.RESEARCHER.name)
    }.getOrDefault(UserRole.RESEARCHER)

    fun clear() = prefs.edit().clear().apply()
}