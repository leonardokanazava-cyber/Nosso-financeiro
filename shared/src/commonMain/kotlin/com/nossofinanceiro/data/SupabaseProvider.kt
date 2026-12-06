package com.nossofinanceiro.data

import com.nossofinanceiro.AppConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.gotrue.FlowType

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
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "nossofinanceiro"
                host = "login-callback"
            }
        }
    }
}
