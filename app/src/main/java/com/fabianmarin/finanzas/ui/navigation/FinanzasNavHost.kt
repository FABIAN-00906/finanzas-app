package com.fabianmarin.finanzas.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.fabianmarin.finanzas.notifications.RendiNotifications
import com.fabianmarin.finanzas.ui.accounts.AccountsScreen
import com.fabianmarin.finanzas.ui.accounts.AccountsStrip
import com.fabianmarin.finanzas.ui.backup.BackupScreen
import com.fabianmarin.finanzas.ui.budgets.BudgetHomeSummary
import com.fabianmarin.finanzas.ui.budgets.BudgetsScreen
import com.fabianmarin.finanzas.ui.categories.CategoriesScreen
import com.fabianmarin.finanzas.ui.debts.DebtsScreen
import com.fabianmarin.finanzas.ui.editor.TransactionEditorScreen
import com.fabianmarin.finanzas.ui.goals.GoalsScreen
import com.fabianmarin.finanzas.ui.home.HomeScreen
import com.fabianmarin.finanzas.ui.payments.PaymentsScreen
import com.fabianmarin.finanzas.ui.payments.UpcomingPaymentsCard
import com.fabianmarin.finanzas.ui.plan.PlanSection
import com.fabianmarin.finanzas.ui.recap.RecapEntry
import com.fabianmarin.finanzas.ui.recap.RecapScreen
import com.fabianmarin.finanzas.ui.recurring.RecurringScreen
import com.fabianmarin.finanzas.ui.settings.SettingsShortcut
import com.fabianmarin.finanzas.ui.statistics.StatisticsScreen
import com.fabianmarin.finanzas.ui.tools.ToolsSection
import com.fabianmarin.finanzas.ui.transactions.TransactionsScreen
import com.fabianmarin.finanzas.ui.work.WorkHomeCard
import com.fabianmarin.finanzas.ui.work.WorkScreen
import com.fabianmarin.finanzas.ui.work.WorkYearScreen

@Composable
fun FinanzasNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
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
        enterTransition = Transitions.enter,
        exitTransition = Transitions.exit,
        popEnterTransition = Transitions.popEnter,
        popExitTransition = Transitions.popExit,
    ) {
        composable(Routes.HOME, deepLinks = listOf(navDeepLink { uriPattern = RendiNotifications.DEEP_LINK_HOME })) {
            HomeScreen(
                onAddTransaction = { type -> openEditor(null, type.name) },
                onOpenTransaction = { id -> openEditor(id, null) },
                onSeeAllTransactions = { openTab(Routes.TRANSACTIONS) },
                onOpenShortcut = { shortcut -> navController.navigate(shortcut.route) },
                workCard = { WorkHomeCard(onOpenWork = { navController.navigate(Routes.WORK) }) },
                accountsStrip = { AccountsStrip(onOpenAccounts = { navController.navigate(Routes.ACCOUNTS) }) },
                planSection = { PlanSection() },
                tools = { ToolsSection() },
                recapEntry = { RecapEntry(onOpenRecap = { period -> navController.navigate(Routes.recap(period.name)) }) },
                upcomingPayments = { UpcomingPaymentsCard(onOpenPayments = { openTab(Routes.PAYMENTS) }) },
                budgetSummary = { BudgetHomeSummary(onOpenBudgets = { openTab(Routes.BUDGETS) }) },
            )
        }
        composable(Routes.TRANSACTIONS) {
            TransactionsScreen(
                onAddTransaction = { openEditor(null, null) },
                onOpenTransaction = { id -> openEditor(id, null) },
            )
        }
        composable(Routes.PAYMENTS, deepLinks = listOf(navDeepLink { uriPattern = RendiNotifications.DEEP_LINK_PAYMENTS })) {
            PaymentsScreen()
        }
        composable(
            Routes.BUDGETS,
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = RendiNotifications.DEEP_LINK_BUDGETS
                },
            ),
        ) { BudgetsScreen() }
        composable(Routes.STATISTICS) { StatisticsScreen() }
        composable(Routes.ACCOUNTS) {
            AccountsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.WORK, deepLinks = listOf(navDeepLink { uriPattern = RendiNotifications.DEEP_LINK_WORK })) {
            WorkScreen(onBack = { navController.popBackStack() }, onOpenYear = { navController.navigate(Routes.WORK_YEAR) })
        }
        composable(Routes.WORK_YEAR) {
            WorkYearScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.DEBTS, deepLinks = listOf(navDeepLink { uriPattern = RendiNotifications.DEEP_LINK_DEBTS })) {
            DebtsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.GOALS) {
            GoalsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.RECURRING) {
            RecurringScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.CATEGORIES) {
            CategoriesScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.RECAP,
            arguments = listOf(navArgument(Routes.ARG_RECAP_PERIOD) { type = NavType.StringType }),
            enterTransition = { scaleIn(tween(380), initialScale = 0.85f) + fadeIn(tween(380)) },
            popExitTransition = { scaleOut(tween(280), targetScale = 0.85f) + fadeOut(tween(280)) },
        ) {
            RecapScreen(
                onClose = {
                    if (navController.currentBackStackEntry?.destination?.route == Routes.RECAP) {
                        navController.popBackStack()
                    }
                },
            )
        }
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
            enterTransition = { slideInVertically(tween(380)) { it / 3 } + fadeIn(tween(380)) },
            popExitTransition = { slideOutVertically(tween(300)) { it / 3 } + fadeOut(tween(300)) },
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

private val SettingsShortcut.route: String
    get() = when (this) {
        SettingsShortcut.WORK -> Routes.WORK
        SettingsShortcut.DEBTS -> Routes.DEBTS
        SettingsShortcut.ACCOUNTS -> Routes.ACCOUNTS
        SettingsShortcut.GOALS -> Routes.GOALS
        SettingsShortcut.RECURRING -> Routes.RECURRING
        SettingsShortcut.CATEGORIES -> Routes.CATEGORIES
        SettingsShortcut.BACKUP -> Routes.BACKUP
    }
