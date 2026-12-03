package io.appfactory.shelfmind.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.shelfmind.R

enum class ShelfTab(val label: String, val icon: ImageVector) {
    SHELF("Shelf", Icons.Filled.Kitchen),
    SCAN("Add", Icons.Filled.QrCodeScanner),
    CHEF("Chef", Icons.Filled.RestaurantMenu),
    GROCERY("Restock", Icons.Filled.ShoppingBasket),
    SETTINGS("Settings", Icons.Filled.Settings),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SHELF -> R.string.nav_shelf
            SCAN -> R.string.nav_add
            CHEF -> R.string.nav_chef
            GROCERY -> R.string.nav_restock
            SETTINGS -> R.string.nav_settings
        }
}
