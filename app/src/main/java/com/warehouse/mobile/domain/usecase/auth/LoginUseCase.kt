package com.warehouse.mobile.domain.usecase.auth

import com.warehouse.mobile.domain.model.LoginResult
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.repository.AuthRepository
import timber.log.Timber
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(username: String, password: String): Result<LoginResult> {
        Timber.d("LoginUseCase invoked - username: $username")
        
        if (username.isBlank()) {
            Timber.w("Login validation failed - username is blank")
            return Result.Error(
                com.warehouse.mobile.domain.model.AppException.ValidationException(
                    message = "Username cannot be empty"
                )
            )
        }

        if (password.isBlank()) {
            Timber.w("Login validation failed - password is blank")
            return Result.Error(
                com.warehouse.mobile.domain.model.AppException.ValidationException(
                    message = "Password cannot be empty"
                )
            )
        }

        Timber.d("Calling authRepository.login")
        return authRepository.login(username, password)
    }
}
