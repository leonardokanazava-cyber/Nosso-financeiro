package com.nossofinanceiro

import com.nossofinanceiro.data.SupabaseProvider
import io.github.jan.supabase.gotrue.handleDeeplinks
import platform.Foundation.NSURL

fun handleAuthCallback(url: NSURL) {
    SupabaseProvider.client.handleDeeplinks(url)
}
