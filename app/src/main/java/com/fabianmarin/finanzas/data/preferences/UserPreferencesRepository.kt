package com.fabianmarin.finanzas.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fabianmarin.finanzas.domain.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Preferencias del usuario guardadas en el dispositivo. */
data class UserPreferences(
    val userName: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Recordatorios de pagos y avisos del plan. */
    val notificationsEnabled: Boolean = true,
    /** Si ya se pidió el permiso de notificaciones (Android 13+), para no insistir. */
    val notificationPermissionAsked: Boolean = false,
    /** Pedir huella, rostro o PIN del dispositivo al abrir la app. */
    val appLockEnabled: Boolean = false,
) {
    val isOnboarded: Boolean get() = !userName.isNullOrBlank()
}

/**
 * Preferencias en DataStore. La primera vez copia lo que había en SharedPreferences (versiones 1.0 a 1.2),
 * así nadie pierde su nombre ni su tema al actualizar.
 */
class UserPreferencesRepository(private val dataStore: DataStore<Preferences>, scope: CoroutineScope) {

    val preferences: Flow<UserPreferences> = dataStore.data.map { it.toUserPreferences() }

    /** Últimas preferencias leídas; null mientras se cargan (la app mantiene el splash en ese momento). */
    val state: StateFlow<UserPreferences?> = preferences.stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun setUserName(name: String) {
        dataStore.edit { it[KEY_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_APP_LOCK] = enabled }
    }

    /** Avisos de presupuesto que ya salieron (ver BudgetAlerts.key), para no repetirlos. */
    val sentBudgetAlerts: Flow<Set<String>> = dataStore.data.map { it[KEY_BUDGET_ALERTS].orEmpty() }

    /** Guarda los avisos enviados y olvida los de meses anteriores a [keepPrefix]. */
    suspend fun markBudgetAlertsSent(keys: Set<String>, keepPrefix: String) {
        if (keys.isEmpty()) return
        dataStore.edit { prefs ->
            prefs[KEY_BUDGET_ALERTS] = prefs[KEY_BUDGET_ALERTS].orEmpty().filter { it.startsWith(keepPrefix) }.toSet() + keys
        }
    }

    suspend fun markNotificationPermissionAsked() {
        dataStore.edit { it[KEY_PERMISSION_ASKED] = true }
    }

    private fun Preferences.toUserPreferences() = UserPreferences(
        userName = this[KEY_NAME],
        themeMode = this[KEY_THEME]?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } } ?: ThemeMode.SYSTEM,
        notificationsEnabled = this[KEY_NOTIFICATIONS] ?: true,
        notificationPermissionAsked = this[KEY_PERMISSION_ASKED] ?: false,
        appLockEnabled = this[KEY_APP_LOCK] ?: false,
    )

    companion object {
        /** Nombre del archivo de SharedPreferences que usaban las versiones anteriores. */
        internal const val LEGACY_FILE_NAME = "rendi_preferences"

        private val KEY_NAME = stringPreferencesKey("user_name")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val KEY_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        private val KEY_APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        private val KEY_BUDGET_ALERTS = stringSetPreferencesKey("sent_budget_alerts")

        /** Copia las preferencias de SharedPreferences a DataStore la primera vez y luego borra el archivo viejo. */
        fun migrations(context: Context) = listOf(SharedPreferencesMigration(context, LEGACY_FILE_NAME))

        val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
            name = "user_preferences",
            produceMigrations = ::migrations,
        )
    }
}
