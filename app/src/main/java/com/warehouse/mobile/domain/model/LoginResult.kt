package com.warehouse.mobile.domain.model

data class LoginResult(
    val authToken: AuthToken,
    val user: User
)
