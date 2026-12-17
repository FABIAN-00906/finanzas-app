package com.fabianmarin.finanzas.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.ui.theme.CategoryPalette

/** Cuadrícula de íconos; el elegido se resalta con [color]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconPicker(keys: List<String>, selected: String, color: Long, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.forEach { key ->
            val isSelected = key == selected
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color(color).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(2.dp, if (isSelected) Color(color) else Color.Transparent, CircleShape)
                    .clickable { onSelect(key) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    CategoryIcons.forKey(key),
                    contentDescription = key,
                    tint = if (isSelected) Color(color) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Paleta de colores de la app para categorías, cuentas y metas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(selected: Long, onSelect: (Long) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CategoryPalette.forEach { option ->
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(option)).clickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                if (option == selected) Icon(Icons.Filled.Check, contentDescription = "Color elegido", tint = Color.White)
            }
        }
    }
}
