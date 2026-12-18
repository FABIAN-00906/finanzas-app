package com.fabianmarin.finanzas.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fabianmarin.finanzas.isQuickAdd
import com.fabianmarin.finanzas.ui.navigation.FinanzasNavHost
import com.fabianmarin.finanzas.ui.navigation.TopLevelDestination
import com.fabianmarin.finanzas.ui.quickadd.QuickAddButton
import com.fabianmarin.finanzas.ui.quickadd.QuickAddSheet
import com.fabianmarin.finanzas.ui.quickadd.QuickAddViewModel
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.ui.undo.UndoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/** Contenedor principal: barra inferior, botón de gasto rápido y grafo de navegación. */
@Composable
fun FinanzasAppUi(
    undoManager: UndoManager,
    newIntents: Flow<Intent>,
    openQuickAddOnStart: Boolean,
    quickAddViewModel: QuickAddViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { destination ->
        currentDestination?.hierarchy?.any { it.route == destination.route } == true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickAdd by rememberSaveable { mutableStateOf(openQuickAddOnStart) }
    val quickAddState by quickAddViewModel.uiState.collectAsStateWithLifecycle()
    val quickAddCategories by quickAddViewModel.categories.collectAsStateWithLifecycle()
    val quickAddAccounts by quickAddViewModel.accounts.collectAsStateWithLifecycle()

    // Con la app ya abierta, el widget abre el gasto rápido y las notificaciones navegan a su pantalla.
    LaunchedEffect(newIntents) {
        newIntents.collect { intent ->
            if (intent.isQuickAdd()) showQuickAdd = true else navController.handleDeepLink(intent)
        }
    }

    LaunchedEffect(quickAddViewModel) {
        quickAddViewModel.saved.collect { showQuickAdd = false }
    }

    // Un aviso nuevo reemplaza al anterior; si el usuario toca "Deshacer" se revierte el cambio.
    LaunchedEffect(undoManager) {
        undoManager.events.collectLatest { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = "Deshacer",
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) undoManager.undo(event)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) + fadeIn(),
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
                        val accent = destination.accent()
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
                                // Al elegir la pestaña el ícono salta y gira un poco, con rebote.
                                val lift by animateFloatAsState(
                                    targetValue = if (selected) 1f else 0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                    label = "tabIcon",
                                )
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label,
                                    modifier = Modifier.graphicsLayer {
                                        val scale = 1f + 0.18f * lift
                                        scaleX = scale
                                        scaleY = scale
                                        translationY = -4.dp.toPx() * lift
                                        rotationZ = -8f * lift * (1f - lift) * 4f
                                    },
                                )
                            },
                            label = { Text(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = accent.copy(alpha = INDICATOR_ALPHA),
                                selectedIconColor = accent,
                                selectedTextColor = accent,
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
            onKey = quickAddViewModel::pressKey,
            onCategorySelect = quickAddViewModel::setCategory,
            onAccountSelect = quickAddViewModel::setAccount,
            onNoteChange = quickAddViewModel::setNote,
            onVoice = quickAddViewModel::applyVoice,
            onSave = quickAddViewModel::save,
            onDismiss = { showQuickAdd = false },
        )
    }
}

/** Cada sección tiene su acento vivo dentro de la familia índigo/esmeralda. */
@Composable
private fun TopLevelDestination.accent(): Color = with(FinanzasTheme.colors.sections) {
    when (this@accent) {
        TopLevelDestination.HOME -> home
        TopLevelDestination.TRANSACTIONS -> history
        TopLevelDestination.PAYMENTS -> payments
        TopLevelDestination.BUDGETS -> budgets
        TopLevelDestination.STATISTICS -> analysis
    }
}

private const val INDICATOR_ALPHA = 0.18f
