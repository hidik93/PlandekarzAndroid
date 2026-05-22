package com.warehouse.mobile.presentation.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.usecase.auth.GetCurrentUserUseCase
import com.warehouse.mobile.domain.usecase.auth.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    init {
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            when (val result = getCurrentUserUseCase()) {
                is Result.Success -> {
                    _state.update { it.copy(user = result.data) }
                    Timber.d("Current user loaded: ${result.data?.username}")
                }
                is Result.Error -> {
                    Timber.e("Failed to load current user: ${result.exception.message}")
                }
                is Result.Loading -> {
                }
            }
        }
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            when (logoutUseCase()) {
                is Result.Success -> {
                    Timber.d("Logout successful")
                    _state.update { it.copy(isLoading = false, isLoggedOut = true) }
                }
                is Result.Error -> {
                    Timber.e("Logout failed but continuing")
                    _state.update { it.copy(isLoading = false, isLoggedOut = true) }
                }
                is Result.Loading -> {
                }
            }
        }
    }
}
