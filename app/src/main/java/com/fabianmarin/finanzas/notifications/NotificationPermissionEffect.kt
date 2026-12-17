package com.fabianmarin.finanzas.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Pide una sola vez el permiso de notificaciones (Android 13+) después de la bienvenida. */
@Composable
fun NotificationPermissionEffect(preferencesRepository: UserPreferencesRepository) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { preferencesRepository.setNotificationsEnabled(granted) }
    }
    LaunchedEffect(Unit) {
        val preferences = preferencesRepository.preferences.first()
        if (!preferences.notificationPermissionAsked && !RendiNotifications.canNotify(context)) {
            preferencesRepository.markNotificationPermissionAsked()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
