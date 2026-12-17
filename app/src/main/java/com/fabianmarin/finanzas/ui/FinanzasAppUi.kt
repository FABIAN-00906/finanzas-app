package com.fabianmarin.finanzas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.navigation.FinanzasNavHost
import com.fabianmarin.finanzas.ui.navigation.TopLevelDestination
import com.fabianmarin.finanzas.ui.quickadd.QuickAddButton
import com.fabianmarin.finanzas.ui.quickadd.QuickAddSheet
import com.fabianmarin.finanzas.ui.quickadd.QuickAddViewModel
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Contenedor principal: barra inferior, botón de gasto rápido y grafo de navegación. */
@Composable
fun FinanzasAppUi(
    quickAddViewModel: QuickAddViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.route } == true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    val quickAddState by quickAddViewModel.uiState.collectAsStateWithLifecycle()
    val quickAddCategories by quickAddViewModel.categories.collectAsStateWithLifecycle()
    val quickAddAccounts by quickAddViewModel.accounts.collectAsStateWithLifecycle()
    val quickAddResult by quickAddViewModel.result.collectAsStateWithLifecycle()

    LaunchedEffect(quickAddResult) {
        quickAddResult?.let { result ->
            showQuickAdd = false
            val kind = if (result.type == TransactionType.EXPENSE) "Gasto" else "Ingreso"
            snackbarHostState.showSnackbar("✅ $kind de ${MoneyFormatter.format(result.amountCents)} en ${result.categoryName}")
            quickAddViewModel.resultShown()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                QuickAddButton(onClick = { showQuickAdd = true })
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        FinanzasNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showQuickAdd) {
        QuickAddSheet(
            state = quickAddState,
            categories = quickAddCategories,
            accounts = quickAddAccounts,
            onTypeChange = quickAddViewModel::setType,
            onAmountChange = quickAddViewModel::setAmount,
            onCategorySelect = quickAddViewModel::setCategory,
            onAccountSelect = quickAddViewModel::setAccount,
            onNoteChange = quickAddViewModel::setNote,
            onSave = quickAddViewModel::save,
            onDismiss = { showQuickAdd = false },
        )
    }
}
