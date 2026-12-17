package com.fabianmarin.finanzas.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.recap.RecapPeriod
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme

/** Tarjeta del inicio que abre el recap del día o del mes. */
@Composable
fun RecapEntry(onOpenRecap: (RecapPeriod) -> Unit, modifier: Modifier = Modifier) {
    val gradients = FinanzasTheme.colors.accentGradients
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                "Tu recap",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            "Repasa tus gastos en cartitas y recibe un consejo al final.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RecapButton("☀️ Hoy", gradients[2], Modifier.weight(1f)) { onOpenRecap(RecapPeriod.DAY) }
            RecapButton("🗓️ Este mes", gradients[0], Modifier.weight(1f)) { onOpenRecap(RecapPeriod.MONTH) }
        }
    }
}

@Composable
private fun RecapButton(label: String, gradient: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.large)
            .background(Brush.horizontalGradient(gradient))
            .padding(vertical = 14.dp),
        textAlign = TextAlign.Center,
    )
}
