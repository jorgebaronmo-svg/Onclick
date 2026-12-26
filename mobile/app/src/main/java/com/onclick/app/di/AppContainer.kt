package com.onclick.app.di

import android.content.Context
import com.onclick.app.core.network.ApiService
import com.onclick.app.core.network.RetrofitProvider
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.repository.AdminRepository
import com.onclick.app.data.repository.AuthRepository
import com.onclick.app.data.repository.CatalogRepository
import com.onclick.app.data.repository.ReservasRepository

class AppContainer(context: Context) {
    val sessionManager: SessionManager by lazy {
        SessionManager(context.applicationContext)
    }

    val apiService: ApiService by lazy {
        RetrofitProvider.createApiService { sessionManager.getCachedToken() }
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(apiService, sessionManager)
    }

    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(apiService, sessionManager)
    }

    val reservasRepository: ReservasRepository by lazy {
        ReservasRepository(apiService, sessionManager)
    }

    val adminRepository: AdminRepository by lazy {
        AdminRepository(apiService, sessionManager)
    }
}
