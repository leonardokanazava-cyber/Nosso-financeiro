package com.nossofinanceiro

import com.nossofinanceiro.data.SupabaseProvider
import platform.Foundation.NSURL

fun handleAuthCallback(url: NSURL) {
    SupabaseProvider.client.handleDeeplinks(url)
}
