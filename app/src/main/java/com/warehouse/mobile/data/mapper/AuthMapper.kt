package com.warehouse.mobile.data.mapper

import com.warehouse.mobile.data.remote.api.dto.response.LoginResponse
import com.warehouse.mobile.data.remote.api.dto.response.RefreshTokenResponse
import com.warehouse.mobile.data.remote.api.dto.response.UserResponse
import com.warehouse.mobile.domain.model.AuthToken
import com.warehouse.mobile.domain.model.User

fun LoginResponse.toAuthToken(): AuthToken {
    return AuthToken(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresIn = expiresIn,
        tokenType = tokenType
    )
}

fun RefreshTokenResponse.toAuthToken(existingRefreshToken: String): AuthToken {
    return AuthToken(
        accessToken = accessToken,
        refreshToken = existingRefreshToken,
        expiresIn = expiresIn,
        tokenType = tokenType
    )
}

fun UserResponse.toDomain(): User {
    return User(
        id = id,
        username = username,
        fullName = fullName,
        email = email,
        roles = roles,
        lastLogin = lastLogin
    )
}

fun LoginResponse.toUser(): User {
    return user.toDomain()
}
