package com.fabianmarin.finanzas.data.preferences

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.domain.model.ThemeMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserPreferencesRepositoryTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var file: File

    @Before
    fun setUp() {
        file = context.preferencesDataStoreFile("preferencias-prueba-${System.nanoTime()}")
        context.deleteSharedPreferences(UserPreferencesRepository.LEGACY_FILE_NAME)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
        context.deleteSharedPreferences(UserPreferencesRepository.LEGACY_FILE_NAME)
    }

    private fun repository() = UserPreferencesRepository(
        PreferenceDataStoreFactory.create(
            scope = scope,
            migrations = UserPreferencesRepository.migrations(context),
            produceFile = { file },
        ),
        scope,
    )

    @Test
    fun conservaLoQueHabiaEnSharedPreferences() = runBlocking {
        context.getSharedPreferences(UserPreferencesRepository.LEGACY_FILE_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            putString("user_name", "Fabián")
            putString("theme_mode", "DARK")
            putBoolean("notifications_enabled", false)
        }

        val preferences = repository().preferences.first()

        assertEquals("Fabián", preferences.userName)
        assertEquals(ThemeMode.DARK, preferences.themeMode)
        assertFalse(preferences.notificationsEnabled)
        assertTrue(preferences.isOnboarded)
    }

    @Test
    fun unaInstalacionNuevaEmpiezaConValoresPorDefecto() = runBlocking {
        val preferences = repository().preferences.first()

        assertEquals(UserPreferences(), preferences)
        assertFalse(preferences.isOnboarded)
    }

    @Test
    fun guardaLosCambios() = runBlocking {
        val repository = repository()
        repository.setUserName("  Ana  ")
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.markNotificationPermissionAsked()
        repository.setAppLockEnabled(true)

        val preferences = repository.preferences.first()
        assertEquals("Ana", preferences.userName)
        assertEquals(ThemeMode.LIGHT, preferences.themeMode)
        assertTrue(preferences.notificationPermissionAsked)
        assertTrue(preferences.appLockEnabled)
    }

    @Test
    fun recuerdaLosAvisosDePresupuestoSoloDelMes() = runBlocking {
        val repository = repository()
        repository.markBudgetAlertsSent(setOf("2026-11:1:80"), keepPrefix = "2026-11:")
        repository.markBudgetAlertsSent(setOf("2026-12:1:80", "2026-12:2:pasado"), keepPrefix = "2026-12:")

        assertEquals(setOf("2026-12:1:80", "2026-12:2:pasado"), repository.sentBudgetAlerts.first())
    }
}
