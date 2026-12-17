package com.fabianmarin.finanzas.ui.recap

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.recap.Advice
import com.fabianmarin.finanzas.domain.recap.RecapPeriod
import com.fabianmarin.finanzas.domain.recap.RecapReport
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.DarkSystemBarsWhileVisible
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.ui.theme.Slate100
import com.fabianmarin.finanzas.ui.theme.Slate50
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val OnCard = Color.White

/** Recap tipo "historias": una cartita por gasto y al final el informe con consejos. */
@Composable
fun RecapScreen(
    onClose: () -> Unit,
    viewModel: RecapViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    DarkSystemBarsWhileVisible()
    val gradients = FinanzasTheme.colors.brandGradients

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient)),
    ) {
        val current = report
        if (current == null) {
            CircularProgressIndicator(color = OnCard, modifier = Modifier.align(Alignment.Center))
        } else {
            RecapPager(report = current, gradients = gradients, onClose = onClose)
        }
    }
}

@Composable
private fun RecapPager(report: RecapReport, gradients: List<List<Color>>, onClose: () -> Unit) {
    val pages = remember(report) { report.toPages() }
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
            val offset = ((pagerState.currentPage - index) + pagerState.currentPageOffsetFraction).absoluteValue
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.12f * offset.coerceIn(0f, 1f)
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.5f * offset.coerceIn(0f, 1f)
                    }
                    .background(Brush.linearGradient(gradients[index % gradients.size]))
                    .pointerInput(index) {
                        // Toque a la izquierda: atrás. A la derecha: siguiente.
                        detectTapGestures { tap ->
                            val target = if (tap.x < size.width / 3f) index - 1 else index + 1
                            if (target in pages.indices) scope.launch { pagerState.animateScrollToPage(target) }
                        }
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, top = 72.dp, bottom = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Se recompone al volver a la página para repetir la animación de entrada.
                if (pagerState.currentPage == index) {
                    RecapPageContent(page = pages[index], report = report, onClose = onClose)
                }
            }
        }

        RecapTopBar(
            pageCount = pages.size,
            currentPage = pagerState.currentPage,
            period = report.period,
            onClose = onClose,
        )
    }
}

@Composable
private fun RecapTopBar(pageCount: Int, currentPage: Int, period: RecapPeriod, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(pageCount) { index ->
                val fill by animateFloatAsState(
                    targetValue = if (index <= currentPage) 1f else 0f,
                    animationSpec = tween(350),
                    label = "segment",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(OnCard.copy(alpha = 0.3f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fill)
                            .height(4.dp)
                            .background(OnCard),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (period == RecapPeriod.DAY) "Recap de hoy" else "Recap del mes",
                style = MaterialTheme.typography.titleSmall,
                color = OnCard,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar recap", tint = OnCard)
            }
        }
    }
}

@Composable
private fun RecapPageContent(page: RecapPage, report: RecapReport, onClose: () -> Unit) {
    when (page) {
        RecapPage.Intro -> IntroCard(report)
        is RecapPage.Expense -> ExpenseCard(page)
        RecapPage.HiddenExpenses -> HiddenExpensesCard(report)
        RecapPage.TopCategory -> TopCategoryCard(report)
        RecapPage.Comparison -> ComparisonCard(report)
        RecapPage.FinalReport -> FinalReportCard(report, onClose)
    }
}

@Composable
private fun CardColumn(content: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) { content() }
}

@Composable
private fun BigEmoji(emoji: String, index: Int = 0) {
    Text(emoji, style = MaterialTheme.typography.displayLarge, modifier = Modifier.enterAnimation(index))
}

@Composable
private fun Headline(text: String, index: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = OnCard,
        textAlign = TextAlign.Center,
        modifier = Modifier.enterAnimation(index),
    )
}

@Composable
private fun Body(text: String, index: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = OnCard.copy(alpha = 0.88f),
        textAlign = TextAlign.Center,
        modifier = Modifier.enterAnimation(index),
    )
}

@Composable
private fun BigMoney(cents: Long, index: Int) {
    AnimatedMoneyText(
        cents = cents,
        format = MoneyFormatter::format,
        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
        color = OnCard,
        modifier = Modifier.enterAnimation(index),
    )
}

@Composable
private fun IntroCard(report: RecapReport) = CardColumn {
    val isDay = report.period == RecapPeriod.DAY
    BigEmoji(if (report.expenses.isEmpty()) "🌱" else "🧾")
    Headline(if (isDay) "Así va tu día" else "Así va tu mes", 1)
    if (report.expenses.isEmpty()) {
        Body("Todavía no hay gastos registrados en este periodo.", 2)
    } else {
        Body(
            "Registraste ${report.expenses.size} ${if (report.expenses.size == 1) "gasto" else "gastos"} por un total de",
            2,
        )
        BigMoney(report.totalExpenseCents, 3)
        Body("Desliza o toca a la derecha para verlos uno por uno 👉", 4)
    }
}

@Composable
private fun ExpenseCard(page: RecapPage.Expense) = CardColumn {
    val transaction = page.transaction
    Text(
        "Gasto ${page.position} de ${page.total}",
        style = MaterialTheme.typography.labelLarge,
        color = OnCard.copy(alpha = 0.8f),
        modifier = Modifier.enterAnimation(0),
    )
    Box(
        modifier = Modifier
            .enterAnimation(1)
            .size(96.dp)
            .clip(CircleShape)
            .background(OnCard),
        contentAlignment = Alignment.Center,
    ) {
        CategoryAvatar(transaction.category, size = 80.dp)
    }
    Headline(transaction.category.name, 2)
    BigMoney(transaction.amountCents, 3)
    if (transaction.note.isNotBlank()) Body("“${transaction.note}”", 4)
    Body(transaction.date.friendlyName().replaceFirstChar { it.uppercase() }, 5)
}

@Composable
private fun HiddenExpensesCard(report: RecapReport) = CardColumn {
    val hidden = report.expenses.drop(MAX_EXPENSE_CARDS)
    BigEmoji("📦")
    Headline("Y ${hidden.size} gastos más", 1)
    Body("Que suman", 2)
    BigMoney(hidden.sumOf { it.amountCents }, 3)
}

@Composable
private fun TopCategoryCard(report: RecapReport) = CardColumn {
    val top = report.topCategory ?: return@CardColumn
    BigEmoji("🏆")
    Headline("Tu categoría estrella", 1)
    Box(
        modifier = Modifier
            .enterAnimation(2)
            .size(96.dp)
            .clip(CircleShape)
            .background(OnCard),
        contentAlignment = Alignment.Center,
    ) {
        CategoryAvatar(top.category, size = 80.dp)
    }
    Headline(top.category.name, 3)
    BigMoney(top.totalCents, 4)
    Body("Es el ${(report.topCategoryShare * 100).roundToInt()} % de todo lo que gastaste.", 5)
    report.biggestExpense?.let { biggest ->
        Body("Tu gasto más grande: ${MoneyFormatter.format(biggest.amountCents)} en ${biggest.category.name}.", 6)
    }
}

@Composable
private fun ComparisonCard(report: RecapReport) = CardColumn {
    val previousName = if (report.period == RecapPeriod.DAY) "ayer" else "el mes pasado"
    val change = report.changeVsPrevious
    BigEmoji(
        when {
            change == null -> "⚖️"
            change > 0f -> "📈"
            else -> "📉"
        },
    )
    Headline("¿Cómo te fue?", 1)
    if (report.previousExpenseCents > 0) {
        val text = when {
            change == null || change.absoluteValue < 0.01f -> "Gastaste casi lo mismo que $previousName."
            change > 0f -> "Gastaste ${(change * 100).roundToInt()} % más que $previousName."
            else -> "Gastaste ${(-change * 100).roundToInt()} % menos que $previousName."
        }
        Body(text, 2)
        Body("$previousName: ${MoneyFormatter.format(report.previousExpenseCents)}".replaceFirstChar { it.uppercase() }, 3)
    }
    if (report.totalIncomeCents > 0) {
        Body("Ingresos del periodo: ${MoneyFormatter.format(report.totalIncomeCents)}", 4)
        val positive = report.savingsCents >= 0
        Body(if (positive) "Te quedaron" else "Te faltaron", 5)
        BigMoney(abs(report.savingsCents), 6)
    }
}

@Composable
private fun FinalReportCard(report: RecapReport, onClose: () -> Unit) = CardColumn {
    Headline("Tu informe", 0)
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .enterAnimation(1)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(OnCard.copy(alpha = 0.16f))
            .padding(16.dp),
    ) {
        ReportLine("Gastos", MoneyFormatter.format(report.totalExpenseCents))
        ReportLine("Movimientos", report.expenses.size.toString())
        if (report.totalIncomeCents > 0) {
            ReportLine("Ingresos", MoneyFormatter.format(report.totalIncomeCents))
            ReportLine("Balance", MoneyFormatter.formatSigned(report.savingsCents, report.savingsCents >= 0))
        }
        report.topCategory?.let { ReportLine("Mayor categoría", it.category.name) }
    }
    report.advice.forEachIndexed { index, advice -> AdviceItem(advice, index + 2) }
    Spacer(Modifier.height(4.dp))
    Button(
        onClick = onClose,
        colors = ButtonDefaults.buttonColors(containerColor = OnCard, contentColor = Slate100),
        modifier = Modifier.enterAnimation(report.advice.size + 2),
    ) {
        Text("¡Listo!", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = OnCard.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
        Text(value, color = OnCard, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AdviceItem(advice: Advice, index: Int) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .enterAnimation(index)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(OnCard)
            .padding(14.dp),
    ) {
        Text(advice.emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(advice.title, style = MaterialTheme.typography.titleSmall, color = Slate100, fontWeight = FontWeight.Bold)
            Text(advice.message, style = MaterialTheme.typography.bodyMedium, color = Slate50)
        }
    }
}
