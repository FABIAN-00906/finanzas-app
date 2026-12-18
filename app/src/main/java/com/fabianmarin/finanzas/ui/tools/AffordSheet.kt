package com.fabianmarin.finanzas.ui.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.afford.AffordResult
import com.fabianmarin.finanzas.domain.afford.AffordVerdict
import com.fabianmarin.finanzas.ui.components.MoneyField
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme

/** Hoja de "¿Me alcanza?": responde mientras se escribe el valor de la compra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AffordSheet(check: (String) -> AffordResult?, onDismiss: () -> Unit) {
    var amount by remember { mutableStateOf("") }
    val result = remember(amount) { check(amount) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberFullSheetState()) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("¿Me alcanza? 🤔", style = MaterialTheme.typography.titleLarge)
            Text(
                "Escribe cuánto cuesta y te digo cómo quedas con tus cuentas, los pagos que vienen y tu plan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MoneyField(value = amount, onValueChange = { amount = it }, label = "¿Cuánto cuesta?", errorText = null)
            AnimatedContent(
                targetState = result,
                contentKey = { it?.verdict },
                transitionSpec = {
                    (fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.85f))
                        .togetherWith(fadeOut())
                },
                label = "veredicto",
            ) { value ->
                if (value != null) VerdictCard(value)
            }
        }
    }
}

@Composable
private fun VerdictCard(result: AffordResult) {
    val color = verdictColor(result.verdict)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(color.copy(alpha = 0.14f))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(result.headline, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        result.details.forEach { line -> Text(line, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun verdictColor(verdict: AffordVerdict): Color = when (verdict) {
    AffordVerdict.YES -> FinanzasTheme.colors.income
    AffordVerdict.TIGHT -> FinanzasTheme.colors.warning
    AffordVerdict.NO -> FinanzasTheme.colors.expense
}
