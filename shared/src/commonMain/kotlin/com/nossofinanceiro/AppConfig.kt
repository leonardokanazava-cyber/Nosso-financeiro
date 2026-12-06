package com.nossofinanceiro

expect object AppConfig {
    val supabaseUrl: String
    val supabasePublishableKey: String
}
