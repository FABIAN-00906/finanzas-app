package com.fabianmarin.finanzas.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.ui.components.heroBackground
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.util.SpanishLocale
import com.fabianmarin.finanzas.util.friendlyName
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Copia de seguridad: guardar, restaurar y exportar a Excel con el selector de archivos del sistema. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(onBack: () -> Unit, viewModel: BackupViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lastAutoBackup by viewModel.lastAutoBackupMillis.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmAutoRestore by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportBackup)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::restore)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Copia de seguridad") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
            AutoBackupCard(
                lastSavedMillis = lastAutoBackup,
                enabled = !state.isWorking,
                onSaveNow = viewModel::saveAutoBackupNow,
                onRestore = { confirmAutoRestore = true },
            )
            Text(
                "Si prefieres tener la copia a la mano, guárdala en un archivo y súbela a Drive o a tu correo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BackupAction(
                icon = Icons.Filled.CloudUpload,
                title = "Guardar copia",
                description = "Crea un archivo con todos tus movimientos, cuentas, pagos y metas.",
                action = "Guardar",
                enabled = !state.isWorking,
                onClick = { exportLauncher.launch(viewModel.backupFileName()) },
            )
            BackupAction(
                icon = Icons.Filled.Restore,
                title = "Restaurar copia",
                description = "Reemplaza los datos de este celular por los de un archivo de copia.",
                action = "Elegir archivo",
                enabled = !state.isWorking,
                onClick = { confirmRestore = true },
            )
            BackupAction(
                icon = Icons.Filled.TableChart,
                title = "Exportar a Excel",
                description = "Descarga tus movimientos en CSV para abrirlos en Excel o Google Sheets.",
                action = "Exportar",
                enabled = !state.isWorking,
                onClick = { csvLauncher.launch(viewModel.csvFileName()) },
            )
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("¿Restaurar una copia?") },
            text = { Text("Se borrarán los datos actuales de este celular y quedarán los de la copia. Esto no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }) { Text("Elegir copia") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancelar") } },
        )
    }

    if (confirmAutoRestore) {
        AlertDialog(
            onDismissRequest = { confirmAutoRestore = false },
            title = { Text("¿Volver a la copia automática?") },
            text = {
                Text(
                    "Se borrarán los datos actuales y quedarán los de la copia automática " +
                        "(${lastAutoBackup?.let(::backupTimeText) ?: "sin fecha"}). Esto no se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmAutoRestore = false
                    viewModel.restoreAutoBackup()
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { confirmAutoRestore = false }) { Text("Cancelar") } },
        )
    }
}

/** La copia que Rendi guarda cada noche y Android sube a la cuenta de Google. */
@Composable
private fun AutoBackupCard(lastSavedMillis: Long?, enabled: Boolean, onSaveNow: () -> Unit, onRestore: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .heroBackground()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.CloudDone, contentDescription = null, tint = Color.White) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Copia automática en Google",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    lastSavedMillis?.let { "Última copia: ${backupTimeText(it)}" } ?: "Todavía no hay copia",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
        Text(
            "Cada noche Rendi guarda tus datos y Android los sube a tu cuenta de Google junto con la copia del celular. " +
                "Si cambias de equipo e inicias con la misma cuenta, al instalar Rendi todo vuelve solo.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
        )
        Text(
            "Revisa que esté activa en Ajustes › Google › Copia de seguridad.",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Medium,
        )
        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lastSavedMillis != null) {
                TextButton(onClick = onRestore, enabled = enabled) { Text("Restaurar", color = Color.White) }
            }
            Button(
                modifier = Modifier.pressFeedback(),
                onClick = onSaveNow,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
            ) { Text("Copiar ahora") }
        }
    }
}

/** "Hoy, 1:00 a. m." o "Lunes, 14 de diciembre, 1:00 a. m.". */
private fun backupTimeText(millis: Long): String {
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val hour = time.format(DateTimeFormatter.ofPattern("h:mm a", SpanishLocale))
    return "${time.toLocalDate().friendlyName()}, $hour"
}

@Composable
private fun BackupAction(icon: ImageVector, title: String, description: String, action: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.align(Alignment.End).padding(top = 8.dp).pressFeedback(),
        ) {
            Text(action)
        }
    }
}
