package com.fabianmarin.finanzas.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Campo de dinero de las hojas: solo deja escribir números y muestra el valor formateado debajo. */
@Composable
fun MoneyField(value: String, onValueChange: (String) -> Unit, label: String, errorText: String?, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() || it == ',' || it == '.' }.take(MAX_LENGTH)) },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = { Text("$ ") },
        isError = errorText != null,
        supportingText = { Text(errorText ?: MoneyFormatter.parseToCents(value)?.let(MoneyFormatter::format).orEmpty()) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.large,
    )
}

private const val MAX_LENGTH = 15
