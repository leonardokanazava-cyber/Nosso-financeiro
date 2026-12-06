package com.nossofinanceiro.data

import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.Google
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

    suspend fun signInWithGoogle() {
        auth.signInWith(Google)
    }

    suspend fun signUp(name: String, email: String, password: String) {
        auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("name", name.trim()) }
        }
    }

    suspend fun sendPasswordRecovery(email: String) {
        auth.resetPasswordForEmail(email = email.trim())
    }

    fun hasSession(): Boolean = auth.currentSessionOrNull() != null

    fun currentEmail(): String = auth.currentSessionOrNull()?.user?.email ?: ""

    suspend fun signOut() { auth.signOut() }
}
