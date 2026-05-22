package com.warehouse.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.warehouse.mobile.domain.usecase.auth.IsLoggedInUseCase
import com.warehouse.mobile.presentation.navigation.NavigationGraph
import com.warehouse.mobile.presentation.navigation.Screen
import com.warehouse.mobile.presentation.theme.WarehouseTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var isLoggedInUseCase: IsLoggedInUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            Timber.d("MainActivity onCreate started")

            setContent {
                Timber.d("setContent called")
                WarehouseTheme {
                    val navController = rememberNavController()
                    var isLoggedIn by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(true) }

                    LaunchedEffect(Unit) {
                        isLoggedIn = isLoggedInUseCase()
                        isLoading = false
                        Timber.d("Login state checked: $isLoggedIn")
                    }

                    if (!isLoading) {
                        val startDestination = if (isLoggedIn) {
                            Screen.Main.route
                        } else {
                            Screen.Login.route
                        }

                        Timber.d("Starting navigation with destination: $startDestination")

                        NavigationGraph(
                            navController = navController,
                            startDestination = startDestination
                        )
                    }
                }
            }

            Timber.d("MainActivity onCreate completed")
        } catch (e: Exception) {
            Timber.e(e, "Error in MainActivity onCreate")
            throw e
        }
    }
}
