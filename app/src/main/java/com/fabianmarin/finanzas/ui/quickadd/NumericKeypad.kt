package com.fabianmarin.finanzas.ui.quickadd

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val KeyRows: List<List<AmountKey>> = listOf(
    listOf(AmountKey.Digit(1), AmountKey.Digit(2), AmountKey.Digit(3)),
    listOf(AmountKey.Digit(4), AmountKey.Digit(5), AmountKey.Digit(6)),
    listOf(AmountKey.Digit(7), AmountKey.Digit(8), AmountKey.Digit(9)),
    listOf(AmountKey.Decimal, AmountKey.Digit(0), AmountKey.Delete),
)

/** Teclado numérico propio: más grande y rápido que el del sistema para escribir montos. Mantener ⌫ borra todo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NumericKeypad(onKey: (AmountKey) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .combinedClickable(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKey(key)
                                },
                                onLongClick = if (key == AmountKey.Delete) {
                                    {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onKey(AmountKey.Clear)
                                    }
                                } else {
                                    null
                                },
                            )
                            .semantics { contentDescription = key.description },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (key) {
                            AmountKey.Delete -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null)
                            else -> Text(key.label, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        }
    }
}

private val AmountKey.label: String
    get() = when (this) {
        is AmountKey.Digit -> value.toString()
        AmountKey.Decimal -> ","
        AmountKey.Delete, AmountKey.Clear -> ""
    }

private val AmountKey.description: String
    get() = when (this) {
        is AmountKey.Digit -> value.toString()
        AmountKey.Decimal -> "Coma decimal"
        AmountKey.Delete -> "Borrar"
        AmountKey.Clear -> "Borrar todo"
    }
