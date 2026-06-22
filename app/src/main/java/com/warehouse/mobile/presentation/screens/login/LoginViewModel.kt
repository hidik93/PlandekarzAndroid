package com.warehouse.mobile.presentation.screens.login

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.remote.api.AuthApi
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val authApi: AuthApi,
    @Named("baseUrl") private val baseUrl: String
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    init {
        _state.update { it.copy(baseUrl = baseUrl) }
    }

    fun onUsernameChange(username: String) {
        _state.update { it.copy(username = username, error = null) }
    }

    fun onPasswordChange(password: String) {
        _state.update { it.copy(password = password, error = null) }
    }

    fun onTestConnectionClick() {
        val currentState = _state.value

        if (currentState.isTestingConnection) return

        _state.update { it.copy(isTestingConnection = true, connectionTestResult = null, error = null) }

        viewModelScope.launch {
            try {
                val response = authApi.getCurrentUser()
                val message = if (response.isSuccessful) {
                    "OK (${response.code()})"
                } else {
                    "HTTP ${response.code()}"
                }
                _state.update { it.copy(isTestingConnection = false, connectionTestResult = message) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isTestingConnection = false,
                        connectionTestResult = "Błąd: ${e.javaClass.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    fun onLoginClick() {
        val currentState = _state.value
        
        println("=== LOGIN CLICKED - USERNAME: ${currentState.username} ===")
        Log.e("LOGIN_VM", "=== LOGIN CLICKED - USERNAME: ${currentState.username} ===")
        Timber.d("onLoginClick called - username: ${currentState.username}")
        Timber.d("Current state: isLoading=${currentState.isLoading}, password length=${currentState.password.length}")
        
        if (currentState.isLoading) {
            Timber.d("Already loading, returning")
            return
        }

        Timber.d("Setting isLoading to true")
        _state.update { it.copy(isLoading = true, error = null) }

        Timber.d("Launching coroutine")
        viewModelScope.launch {
            Timber.d("Inside coroutine - about to call loginUseCase")
            Timber.d("Calling loginUseCase with username: ${currentState.username.trim()}")
            
            try {
                val result = loginUseCase(
                    username = currentState.username.trim(),
                    password = currentState.password
                )
                Timber.d("LoginUseCase result: $result")

                when (result) {
                    is Result.Success -> {
                        Timber.d("Login successful")
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isLoginSuccessful = true,
                                error = null
                            )
                        }
                    }
                    is Result.Error -> {
                        Timber.e("Login failed: ${result.exception.message}")
                        _state.update {
                            it.copy(
                                isLoading = false,
                                error = result.exception.message,
                                isLoginSuccessful = false
                            )
                        }
                    }
                    is Result.Loading -> {
                        Timber.d("Result is Loading state")
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Exception caught in onLoginClick coroutine")
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Error: ${e.message}",
                        isLoginSuccessful = false
                    )
                }
            }
        }
    }
}
