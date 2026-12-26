package com.onclick.app.core.network

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

/**
 * SOLO DEBUG: agrega HttpLoggingInterceptor con Level.HEADERS y redacción de
 * Authorization/Cookie. No usa Level.BODY para evitar registrar password,
 * password_confirmation, código OTP ni token Bearer en Logcat.
 */
object HttpLoggingConfigurator {
    fun apply(builder: OkHttpClient.Builder) {
        val logger = HttpLoggingInterceptor { message ->
            Log.d("OnclickHTTP", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.HEADERS
            redactHeader("Authorization")
            redactHeader("Cookie")
        }
        builder.addInterceptor(logger)
    }
}
