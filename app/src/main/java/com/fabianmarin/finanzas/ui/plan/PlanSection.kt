package com.fabianmarin.finanzas.ui.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.plan.PlanProgress
import com.fabianmarin.finanzas.domain.plan.PlanStatus
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

/** Tarjeta del plan "que rinda la plata": invita a crearlo o muestra cómo va. */
@Composable
fun PlanSection(
    modifier: Modifier = Modifier,
    viewModel: PlanViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    if (state.isLoading) return

    AnimatedContent(
        targetState = state.progress,
        transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(200)) },
        contentKey = { it == null },
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        label = "plan",
    ) { progress ->
        if (progress == null) {
            CreatePlanCard(onClick = { editing = true })
        } else {
            ActivePlanCard(progress = progress, onClick = { editing = true })
        }
    }

    if (editing) {
        PlanSheet(
            current = state.progress,
            onDismiss = { editing = false },
            onSave = { id, name, amount, start, duration ->
                val saved = viewModel.savePlan(id, name, amount, start, duration)
                if (saved) editing = false
                saved
            },
            onDelete = { id ->
                viewModel.deletePlan(id)
                editing = false
            },
        )
    }
}

@Composable
private fun CreatePlanCard(onClick: () -> Unit) {
    val gradient = FinanzasTheme.colors.accentGradients[3]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(gradient))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("¿Tu plata tiene que rendir?", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(
                "Dinos cuánto tienes y hasta cuándo, y te decimos cuánto puedes gastar cada día.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun ActivePlanCard(progress: PlanProgress, onClick: () -> Unit) {
    val statusColor = when (progress.status) {
        PlanStatus.ON_TRACK -> Color(0xFF34D399)
        PlanStatus.CAREFUL -> Color(0xFFFBBF24)
        PlanStatus.OVER -> Color(0xFFFB7185)
    }
    val statusText = when (progress.status) {
        PlanStatus.ON_TRACK -> "Vas muy bien"
        PlanStatus.CAREFUL -> "Vas un poco rápido"
        PlanStatus.OVER -> "Se acabó el plan"
    }
    val money by animateFloatAsState(progress.moneyProgress, tween(900), label = "money")
    val time by animateFloatAsState(progress.timeProgress, tween(900), label = "time")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.accentGradients[1]))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                progress.plan.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                    Spacer(Modifier.width(6.dp))
                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Hoy puedes gastar", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        AnimatedMoneyText(
            cents = progress.leftTodayCents.coerceAtLeast(0),
            format = MoneyFormatter::format,
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
        )
        if (progress.leftTodayCents < 0) {
            Text(
                "Hoy te pasaste ${MoneyFormatter.format(abs(progress.leftTodayCents))}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
        Spacer(Modifier.height(14.dp))
        PlanBar("Plata usada", money, "${MoneyFormatter.formatCompact(progress.spentCents)} de ${MoneyFormatter.formatCompact(progress.plan.amountCents)}")
        Spacer(Modifier.height(8.dp))
        PlanBar("Tiempo", time, "Día ${progress.elapsedDays} de ${progress.totalDays}")
        Spacer(Modifier.height(12.dp))
        Text(
            text = when {
                progress.status == PlanStatus.OVER -> "Gastaste todo el plan. Ajusta el monto o crea uno nuevo."
                progress.runOutDate != null ->
                    "A este ritmo la plata te alcanza hasta el ${progress.runOutDate.friendlyName().replaceFirstChar { it.lowercase() }}."
                else -> "Te quedan ${MoneyFormatter.format(progress.remainingCents)} para ${progress.remainingDays} días. ¡Te alcanza!"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.92f),
        )
    }
}

@Composable
private fun PlanBar(label: String, value: Float, caption: String) {
    Column {
        Row {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.weight(1f))
            Text(caption, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlanSheet(
    current: PlanProgress?,
    onDismiss: () -> Unit,
    onSave: (Long?, String, String, LocalDate, PlanDuration) -> Boolean,
    onDelete: (Long) -> Unit,
) {
    val plan = current?.plan
    var name by remember { mutableStateOf(plan?.name ?: "Mi plan") }
    var amount by remember { mutableStateOf(plan?.amountCents?.let(MoneyFormatter::toEditableText).orEmpty()) }
    var start by remember { mutableStateOf(plan?.startDate ?: LocalDate.now()) }
    var duration by remember {
        mutableStateOf(
            plan?.let { existing -> PlanDuration.entries.firstOrNull { it.endDate(existing.startDate) == existing.endDate } }
                ?: PlanDuration.MONTH,
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var pickDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (plan == null) "Nuevo plan" else "Editar plan", style = MaterialTheme.typography.titleLarge)
            Text(
                "Ej: me dieron $ 1.000.000 y me tiene que durar 1 mes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("¿Cuánta plata tienes?") },
                prefix = { Text("$ ") },
                singleLine = true,
                isError = error != null,
                supportingText = { Text(error ?: MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty()) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            Text("¿Cuánto tiempo te tiene que durar?", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanDuration.entries.forEach { option ->
                    FilterChip(
                        selected = duration == option,
                        onClick = { duration = option },
                        label = { Text(option.label) },
                    )
                }
            }
            OutlinedCard(onClick = { pickDate = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Desde ${start.friendlyName()}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "Hasta ${duration.endDate(start).friendlyName()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (plan != null) {
                    OutlinedButton(
                        onClick = { onDelete(plan.id) },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                }
                Button(
                    onClick = { if (!onSave(plan?.id, name, amount, start, duration)) error = "Ingresa un monto válido" },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Guardar plan") }
            }
        }
    }

    if (pickDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = start.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        start = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickDate = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
