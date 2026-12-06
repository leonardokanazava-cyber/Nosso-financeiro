package com.nossofinanceiro

import platform.Foundation.NSBundle

actual object AppConfig {
    actual val supabaseUrl: String =
        NSBundle.mainBundle.objectForInfoDictionaryKey("SUPABASE_URL") as? String ?: ""
    actual val supabasePublishableKey: String =
        NSBundle.mainBundle.objectForInfoDictionaryKey("SUPABASE_PUBLISHABLE_KEY") as? String ?: "sb_publishable_iJc591NYapnIOEyKtYMmUQ_ZZ2Ew4Hk"
}
