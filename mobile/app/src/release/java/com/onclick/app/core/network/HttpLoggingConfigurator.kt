package com.onclick.app.core.network

import okhttp3.OkHttpClient

/**
 * RELEASE: no agrega logging de red.
 */
object HttpLoggingConfigurator {
    fun apply(builder: OkHttpClient.Builder) {
        // Intencionalmente vacío en release
    }
}
