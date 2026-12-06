package com.nossofinanceiro.data

import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.auth
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {
    private val auth get() = SupabaseProvider.client.auth

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUp(name: String, email: String, password: String): Boolean {
        auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("name", name.trim()) }
        }
        // Supabase creates the user's personal workspace through the
        // on_auth_user_created_finance trigger. If email confirmation is
        // disabled, the returned session can be used immediately.
        return hasSession()
    }

    suspend fun sendPasswordRecovery(email: String) {
        auth.resetPasswordForEmail(email = email.trim())
    }

    fun hasSession(): Boolean = auth.currentSessionOrNull() != null

    fun currentEmail(): String = auth.currentSessionOrNull()?.user?.email ?: ""

    suspend fun signOut() { auth.signOut() }
}
