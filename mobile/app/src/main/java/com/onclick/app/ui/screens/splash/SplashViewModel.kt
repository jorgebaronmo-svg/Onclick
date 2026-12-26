package com.onclick.app.ui.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SplashState {
    data object Checking : SplashState
    data object GoLogin : SplashState
    data object GoHome : SplashState
    data class ConnectionError(val message: String) : SplashState
}

class SplashViewModel(
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow<SplashState>(SplashState.Checking)
    val state: StateFlow<SplashState> = _state.asStateFlow()

    init {
        verifySession()
    }

    fun verifySession() {
        viewModelScope.launch {
            _state.value = SplashState.Checking
            val session = sessionManager.getSession()
            if (session == null) {
                _state.value = SplashState.GoLogin
                return@launch
            }

            when (val result = authRepository.fetchMe(notifyOnUnauthorized = false)) {
                is ApiResult.Success -> _state.value = SplashState.GoHome
                is ApiResult.Error -> {
                    if (result.error.code == 401 || result.error.code == 403) {
                        sessionManager.clearSession()
                        _state.value = SplashState.GoLogin
                    } else {
                        _state.value = SplashState.ConnectionError(result.error.message)
                    }
                }
            }
        }
    }

    fun continueToHomeOffline() {
        _state.value = SplashState.GoHome
    }

    fun switchAccount() {
        viewModelScope.launch {
            sessionManager.clearSession()
            _state.value = SplashState.GoLogin
        }
    }
}
