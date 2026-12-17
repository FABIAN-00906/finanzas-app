package com.fabianmarin.finanzas.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.ui.graphics.vector.ImageVector

/** Pantallas principales accesibles desde la barra de navegación inferior. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(Routes.HOME, "Inicio", Icons.Filled.Home, Icons.Outlined.Home),
    TRANSACTIONS(
        Routes.TRANSACTIONS,
        "Movimientos",
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong,
    ),
    BUDGETS(Routes.BUDGETS, "Presupuestos", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    STATISTICS(Routes.STATISTICS, "Estadísticas", Icons.Filled.Insights, Icons.Outlined.Insights),
}

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val BUDGETS = "budgets"
    const val STATISTICS = "statistics"

    const val ARG_TRANSACTION_ID = "transactionId"
    const val ARG_TRANSACTION_TYPE = "type"
    const val TRANSACTION_EDITOR =
        "transaction/editor?$ARG_TRANSACTION_ID={$ARG_TRANSACTION_ID}&$ARG_TRANSACTION_TYPE={$ARG_TRANSACTION_TYPE}"

    const val ARG_RECAP_PERIOD = "period"
    const val RECAP = "recap/{$ARG_RECAP_PERIOD}"

    fun recap(period: String): String = "recap/$period"

    fun transactionEditor(transactionId: Long? = null, type: String? = null): String =
        "transaction/editor?$ARG_TRANSACTION_ID=${transactionId ?: -1L}&$ARG_TRANSACTION_TYPE=${type.orEmpty()}"
}
