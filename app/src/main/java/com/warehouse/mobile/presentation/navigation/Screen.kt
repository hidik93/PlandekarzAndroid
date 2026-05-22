package com.warehouse.mobile.presentation.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Main : Screen("main")
    object ReceivePallet : Screen("receive_pallet")
    object SendShipment : Screen("send_shipment")
}
