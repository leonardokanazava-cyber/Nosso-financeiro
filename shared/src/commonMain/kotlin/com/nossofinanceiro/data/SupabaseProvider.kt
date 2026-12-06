package com.nossofinanceiro.data

import com.nossofinanceiro.AppConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.functions.Functions

object SupabaseProvider {
    val client by lazy {
        require(AppConfig.supabaseUrl.isNotBlank()) {
            "Configure SUPABASE_URL nas propriedades locais do projeto."
        }
        require(AppConfig.supabasePublishableKey.isNotBlank()) {
            "Configure SUPABASE_PUBLISHABLE_KEY nas propriedades locais do projeto."
        }
        createSupabaseClient(
            supabaseUrl = AppConfig.supabaseUrl,
            supabaseKey = AppConfig.supabasePublishableKey
        ) {
            install(Postgrest)
            install(Storage)
            install(Functions)
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "nossofinanceiro"
                host = "login-callback"
            }
        }
    }
}
