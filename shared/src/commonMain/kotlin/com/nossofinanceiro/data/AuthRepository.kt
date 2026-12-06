package com.nossofinanceiro.data

import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.providers.Google

class AuthRepository {
    private val auth get() = SupabaseProvider.client.auth

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUp(email: String, password: String) {
        auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun sendPasswordRecovery(email: String) {
        auth.resetPasswordForEmail(email.trim())
    }

    suspend fun signInWithGoogle() {
        auth.signInWith(Google)
    }

    fun isConfigured(): Boolean =
        runCatching {
            SupabaseProvider.client
            true
        }.getOrDefault(false)
}
