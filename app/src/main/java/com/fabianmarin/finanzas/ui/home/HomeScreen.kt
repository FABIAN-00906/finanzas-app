package com.fabianmarin.finanzas.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.ThemeMode
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.MonthSelector
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.components.TransactionRow
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.components.heroBackground
import com.fabianmarin.finanzas.ui.settings.SettingsSheet
import com.fabianmarin.finanzas.ui.settings.SettingsShortcut
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.ui.theme.isDark
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddTransaction: (TransactionType) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenShortcut: (SettingsShortcut) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    workCard: @Composable () -> Unit = {},
    accountsStrip: @Composable () -> Unit = {},
    planSection: @Composable () -> Unit = {},
    tools: @Composable () -> Unit = {},
    recapEntry: @Composable () -> Unit = {},
    upcomingPayments: @Composable () -> Unit = {},
    budgetSummary: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.isDark

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            greeting(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (state.userName.isBlank()) "Hola 👋" else "Hola, ${state.userName} 👋",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
                actions = {
                    ThemeToggle(
                        isDark = isDark,
                        onToggle = { viewModel.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
                    )
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Ajustes")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth, viewModel::setMonth)
                }
            }
            item {
                BalanceCard(
                    balanceCents = state.balanceCents,
                    incomeCents = state.incomeCents,
                    expenseCents = state.expenseCents,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).enterAnimation(0),
                )
            }
            state.week?.let { week ->
                item { WeekBalanceCard(week, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).enterAnimation(1)) }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).enterAnimation(1),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionButton(
                        label = "Ingreso",
                        icon = Icons.Filled.Add,
                        color = FinanzasTheme.colors.income,
                        onClick = { onAddTransaction(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionButton(
                        label = "Gasto",
                        icon = Icons.Filled.Remove,
                        color = FinanzasTheme.colors.expense,
                        onClick = { onAddTransaction(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item { Box(Modifier.enterAnimation(2)) { workCard() } }
            item { Box(Modifier.enterAnimation(2)) { accountsStrip() } }
            item { Box(Modifier.enterAnimation(2)) { planSection() } }
            item { Box(Modifier.enterAnimation(2)) { tools() } }
            item { Box(Modifier.enterAnimation(3)) { upcomingPayments() } }
            item { Box(Modifier.enterAnimation(3)) { recapEntry() } }
            item { Box(Modifier.enterAnimation(4)) { budgetSummary() } }
            if (state.topExpenses.isNotEmpty()) {
                item {
                    SectionHeader("Mayores gastos", modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp))
                }
                item {
                    TopExpensesCard(
                        totals = state.topExpenses,
                        totalExpenseCents = state.expenseCents,
                        modifier = Modifier.padding(horizontal = 16.dp).enterAnimation(5),
                    )
                }
            }
            item {
                SectionHeader(
                    title = "Movimientos recientes",
                    actionLabel = "Ver todos",
                    onAction = onSeeAllTransactions,
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp),
                )
            }
            if (state.recent.isEmpty() && !state.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "Aún no tienes movimientos",
                        message = "Registra tu primer gasto con el botón ⚡ o con los botones de arriba.",
                    )
                }
            } else {
                itemsIndexed(state.recent, key = { _, item -> item.id }) { index, transaction ->
                    TransactionRow(
                        transaction = transaction,
                        onClick = { onOpenTransaction(transaction.id) },
                        showDate = true,
                        modifier = Modifier.animateItem().enterAnimation(index + 4),
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            userName = state.userName,
            themeMode = state.themeMode,
            notificationsEnabled = state.notificationsEnabled,
            onNameChange = viewModel::setUserName,
            onThemeModeChange = viewModel::setThemeMode,
            onNotificationsChange = viewModel::setNotificationsEnabled,
            appLockEnabled = state.appLockEnabled,
            onAppLockChange = viewModel::setAppLockEnabled,
            onOpenShortcut = { shortcut ->
                showSettings = false
                onOpenShortcut(shortcut)
            },
            onDismiss = { showSettings = false },
        )
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Buenos días"
    in 12..18 -> "Buenas tardes"
    else -> "Buenas noches"
}

/** Botón sol/luna que gira al cambiar entre modo claro y oscuro. */
@Composable
private fun ThemeToggle(isDark: Boolean, onToggle: () -> Unit) {
    val rotation by animateFloatAsState(if (isDark) 360f else 0f, tween(600), label = "themeRotation")
    IconButton(onClick = onToggle) {
        AnimatedContent(
            targetState = isDark,
            transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
            label = "themeIcon",
        ) { dark ->
            Icon(
                imageVector = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (dark) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                modifier = Modifier.rotate(rotation),
            )
        }
    }
}

@Composable
private fun BalanceCard(balanceCents: Long, incomeCents: Long, expenseCents: Long, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .heroBackground(),
    ) {
        // Círculos decorativos semitransparentes
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-40).dp)
                .size(160.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = 30.dp)
                .size(110.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
        )
        Column(Modifier.padding(24.dp)) {
            Text("Balance del mes", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(4.dp))
            AnimatedMoneyText(
                cents = balanceCents,
                format = MoneyFormatter::formatSignedIfNegative,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BalancePill("Ingresos", incomeCents, Icons.Filled.ArrowDownward, Modifier.weight(1f))
                BalancePill("Gastos", expenseCents, Icons.Filled.ArrowUpward, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BalancePill(label: String, cents: Long, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
            AnimatedMoneyText(
                cents = cents,
                format = MoneyFormatter::formatCompact,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun QuickActionButton(label: String, icon: ImageVector, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(56.dp)
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.large)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun TopExpensesCard(totals: List<CategoryTotal>, totalExpenseCents: Long, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            totals.forEach { total ->
                val share = if (totalExpenseCents > 0) total.totalCents.toFloat() / totalExpenseCents else 0f
                val animatedShare by animateFloatAsState(share, tween(900), label = "share")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(total.category, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(total.category.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(MoneyFormatter.format(total.totalCents), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedShare },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = Color(total.category.color),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }
}
