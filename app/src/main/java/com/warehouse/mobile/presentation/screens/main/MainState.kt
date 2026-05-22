package com.warehouse.mobile.presentation.screens.main

import com.warehouse.mobile.domain.model.User

data class MainState(
    val user: User? = null,
    val isLoading: Boolean = false,
    val isLoggedOut: Boolean = false
)
