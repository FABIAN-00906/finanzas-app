package com.fabianmarin.finanzas.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Traduce la clave de ícono guardada en la base de datos a un ícono de Material. */
object CategoryIcons {
    private val icons: Map<String, ImageVector> = mapOf(
        "restaurant" to Icons.Filled.Restaurant,
        "cart" to Icons.Filled.ShoppingCart,
        "car" to Icons.Filled.DirectionsCar,
        "home" to Icons.Filled.Home,
        "bolt" to Icons.Filled.Bolt,
        "health" to Icons.Filled.LocalHospital,
        "school" to Icons.Filled.School,
        "movie" to Icons.Filled.Movie,
        "clothes" to Icons.Filled.Checkroom,
        "card" to Icons.Filled.CreditCard,
        "pets" to Icons.Filled.Pets,
        "more" to Icons.Filled.MoreHoriz,
        "payments" to Icons.Filled.Payments,
        "work" to Icons.Filled.Work,
        "store" to Icons.Filled.Storefront,
        "trending" to Icons.AutoMirrored.Filled.TrendingUp,
        "gift" to Icons.Filled.CardGiftcard,
        "money" to Icons.Filled.AttachMoney,
    )

    fun forKey(key: String): ImageVector = icons[key] ?: Icons.Filled.Category
}
