package com.nossofinanceiro

import com.nossofinanceiro.shared.BuildConfig

actual object AppConfig {
    actual val supabaseUrl: String = BuildConfig.SUPABASE_URL
    actual val supabasePublishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY
}
