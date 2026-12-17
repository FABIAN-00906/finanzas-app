package com.fabianmarin.finanzas.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.fabianmarin.finanzas.ui.budgets.BudgetHomeSummary
import com.fabianmarin.finanzas.ui.budgets.BudgetsScreen
import com.fabianmarin.finanzas.ui.components.PlaceholderScreen
import com.fabianmarin.finanzas.ui.editor.TransactionEditorScreen
import com.fabianmarin.finanzas.ui.home.HomeScreen
import com.fabianmarin.finanzas.ui.transactions.TransactionsScreen

@Composable
fun FinanzasNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val openTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openEditor: (Long?, String?) -> Unit = { id, type ->
        navController.navigate(Routes.transactionEditor(id, type))
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onAddTransaction = { type -> openEditor(null, type.name) },
                onOpenTransaction = { id -> openEditor(id, null) },
                onSeeAllTransactions = { openTab(Routes.TRANSACTIONS) },
                budgetSummary = { BudgetHomeSummary(onOpenBudgets = { openTab(Routes.BUDGETS) }) },
            )
        }
        composable(Routes.TRANSACTIONS) {
            TransactionsScreen(
                onAddTransaction = { openEditor(null, null) },
                onOpenTransaction = { id -> openEditor(id, null) },
            )
        }
        composable(Routes.BUDGETS) { BudgetsScreen() }
        composable(Routes.STATISTICS) { PlaceholderScreen("Estadísticas") }
        composable(
            route = Routes.TRANSACTION_EDITOR,
            arguments = listOf(
                navArgument(Routes.ARG_TRANSACTION_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument(Routes.ARG_TRANSACTION_TYPE) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) {
            TransactionEditorScreen(
                onClose = {
                    // Evita cerrar dos veces si el usuario pulsa "Volver" mientras se guarda.
                    if (navController.currentBackStackEntry?.destination?.route == Routes.TRANSACTION_EDITOR) {
                        navController.popBackStack()
                    }
                },
            )
        }
    }
}
