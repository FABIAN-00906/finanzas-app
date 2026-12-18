package com.fabianmarin.finanzas.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.heroBackground

/** Herramientas rápidas del inicio. */
@Composable
fun ToolsSection(viewModel: ToolsViewModel = hiltViewModel()) {
    var showAfford by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToolTile(
            emoji = "🤔",
            title = "¿Me alcanza?",
            subtitle = "Antes de comprar",
            modifier = Modifier.weight(1f),
            onClick = { showAfford = true },
        )
    }
    if (showAfford) AffordSheet(check = viewModel::checkAffordability, onDismiss = { showAfford = false })
}

@Composable
internal fun ToolTile(emoji: String, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.extraLarge)
            .heroBackground()
            .padding(16.dp),
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
    }
}
