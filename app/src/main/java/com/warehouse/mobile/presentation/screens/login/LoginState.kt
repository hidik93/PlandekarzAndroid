package com.warehouse.mobile.presentation.screens.login

data class LoginState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isLoginSuccessful: Boolean = false,
    val baseUrl: String = "",
    val isTestingConnection: Boolean = false,
    val connectionTestResult: String? = null
)
