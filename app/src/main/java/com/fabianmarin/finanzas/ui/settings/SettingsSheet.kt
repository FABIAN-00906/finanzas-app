package com.fabianmarin.finanzas.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.BuildConfig
import com.fabianmarin.finanzas.domain.model.ThemeMode
import com.fabianmarin.finanzas.notifications.RendiNotifications
import com.fabianmarin.finanzas.ui.components.RendiLogo
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.lock.canUseAppLock

/** Hoja inferior de ajustes: nombre del usuario y apariencia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    userName: String,
    themeMode: ThemeMode,
    notificationsEnabled: Boolean,
    onNameChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    appLockEnabled: Boolean,
    onAppLockChange: (Boolean) -> Unit,
    onOpenShortcut: (SettingsShortcut) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(userName) }
    val context = LocalContext.current
    val canAppLock = remember(context) { canUseAppLock(context) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onNotificationsChange(granted)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RendiLogo(size = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Ajustes", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Rendi ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Tu nombre") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Text("Apariencia", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = when (mode) {
                                    ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                                    ThemeMode.DARK -> Icons.Filled.DarkMode
                                },
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            SettingsSwitch(
                icon = Icons.Filled.NotificationsActive,
                title = "Recordatorios",
                subtitle = "Pagos por vencer y avisos del plan, cada día a las 8 a. m.",
                checked = notificationsEnabled,
                onCheckedChange = { enabled ->
                    val needsPermission = enabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !RendiNotifications.canNotify(context)
                    if (needsPermission) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onNotificationsChange(enabled)
                    }
                },
            )
            // Sin huella ni PIN configurado no hay con qué desbloquear, así que la opción ni aparece.
            if (appLockEnabled || canAppLock) {
                SettingsSwitch(
                    icon = Icons.Filled.Fingerprint,
                    title = "Bloqueo con huella",
                    subtitle = "Pide huella, rostro o PIN al abrir Rendi.",
                    checked = appLockEnabled,
                    onCheckedChange = onAppLockChange,
                )
            }
            SettingsShortcut.entries.forEach { shortcut ->
                SettingsLink(shortcut.icon, shortcut.title, shortcut.subtitle, onClick = { onOpenShortcut(shortcut) })
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    if (name.isNotBlank()) onNameChange(name)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).pressFeedback(),
                shape = MaterialTheme.shapes.large,
            ) { Text("Guardar") }
        }
    }
}

/** Fila de ajustes con interruptor. */
@Composable
private fun SettingsSwitch(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Fila de ajustes que abre otra pantalla. */
@Composable
fun SettingsLink(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
