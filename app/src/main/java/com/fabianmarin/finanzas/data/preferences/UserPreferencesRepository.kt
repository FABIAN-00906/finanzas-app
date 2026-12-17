package com.fabianmarin.finanzas.data.preferences

import android.content.Context
import androidx.core.content.edit
import com.fabianmarin.finanzas.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferencias del usuario guardadas en el dispositivo. */
data class UserPreferences(
    val userName: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Recordatorios de pagos y avisos del plan. */
    val notificationsEnabled: Boolean = true,
    /** Si ya se pidió el permiso de notificaciones (Android 13+), para no insistir. */
    val notificationPermissionAsked: Boolean = false,
) {
    val isOnboarded: Boolean get() = !userName.isNullOrBlank()
}

class UserPreferencesRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(read())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    fun setUserName(name: String) {
        prefs.edit { putString(KEY_NAME, name.trim()) }
        _preferences.value = read()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME, mode.name) }
        _preferences.value = read()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS, enabled) }
        _preferences.value = read()
    }

    fun markNotificationPermissionAsked() {
        prefs.edit { putBoolean(KEY_PERMISSION_ASKED, true) }
        _preferences.value = read()
    }

    private fun read() = UserPreferences(
        userName = prefs.getString(KEY_NAME, null),
        themeMode = prefs.getString(KEY_THEME, null)
            ?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } }
            ?: ThemeMode.SYSTEM,
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
        notificationPermissionAsked = prefs.getBoolean(KEY_PERMISSION_ASKED, false),
    )

    private companion object {
        const val FILE_NAME = "rendi_preferences"
        const val KEY_NAME = "user_name"
        const val KEY_THEME = "theme_mode"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_PERMISSION_ASKED = "notification_permission_asked"
    }
}
