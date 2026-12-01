package io.appfactory.shelfmind.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.ui.graphics.vector.ImageVector

enum class ShelfTab(val label: String, val icon: ImageVector) {
    SHELF("Shelf", Icons.Filled.Kitchen),
    SCAN("Add", Icons.Filled.QrCodeScanner),
    CHEF("Chef", Icons.Filled.RestaurantMenu),
    GROCERY("Restock", Icons.Filled.ShoppingBasket),
    SETTINGS("Settings", Icons.Filled.Settings),
}
