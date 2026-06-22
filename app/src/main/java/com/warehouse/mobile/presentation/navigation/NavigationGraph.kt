package com.warehouse.mobile.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.warehouse.mobile.presentation.screens.login.LoginScreen
import com.warehouse.mobile.presentation.screens.login.LoginViewModel
import com.warehouse.mobile.presentation.screens.main.MainScreen
import com.warehouse.mobile.presentation.screens.main.MainViewModel
import com.warehouse.mobile.presentation.screens.pallet.MovePalletScreen
import com.warehouse.mobile.presentation.screens.pallet.ReceivePalletScreen
import com.warehouse.mobile.presentation.screens.shipment.SendShipmentScreen
import com.warehouse.mobile.presentation.screens.shipment.ShipmentScanScreen

@Composable
fun NavigationGraph(
    navController: NavHostController,
    startDestination: String
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            val viewModel: LoginViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            
            LoginScreen(
                state = state,
                onUsernameChange = viewModel::onUsernameChange,
                onPasswordChange = viewModel::onPasswordChange,
                onLoginClick = viewModel::onLoginClick,
                onTestConnectionClick = viewModel::onTestConnectionClick,
                onNavigateToMain = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Main.route) {
            val viewModel: MainViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()
            
            MainScreen(
                state = state,
                onReceivePalletClick = {
                    navController.navigate(Screen.ReceivePallet.route)
                },
                onMovePalletClick = {
                    navController.navigate(Screen.MovePallet.route)
                },
                onSendShipmentClick = {
                    navController.navigate(Screen.SendShipment.route)
                },
                onLogoutClick = viewModel::onLogoutClick,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.ReceivePallet.route) {
            ReceivePalletScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.MovePallet.route) {
            MovePalletScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.SendShipment.route) {
            SendShipmentScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToScan = { shipmentCode ->
                    navController.navigate(Screen.ShipmentScan.createRoute(shipmentCode))
                }
            )
        }

        composable(Screen.ShipmentScan.route) { backStackEntry ->
            val shipmentCode = backStackEntry.arguments?.getString("shipmentCode") ?: ""
            ShipmentScanScreen(
                shipmentCode = shipmentCode,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
