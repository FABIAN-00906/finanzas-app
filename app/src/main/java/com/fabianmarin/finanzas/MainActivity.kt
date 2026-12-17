package com.fabianmarin.finanzas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.domain.security.AppLock
import com.fabianmarin.finanzas.notifications.NotificationPermissionEffect
import com.fabianmarin.finanzas.ui.FinanzasAppUi
import com.fabianmarin.finanzas.ui.lock.LockScreen
import com.fabianmarin.finanzas.ui.onboarding.OnboardingScreen
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.widget.RendiWidget
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferencesRepository: UserPreferencesRepository

    @Inject lateinit var undoManager: UndoManager

    @Inject lateinit var appLock: AppLock


    /** Enlaces que llegan con la app ya abierta (singleTop): notificaciones y el botón del widget. */
    private val newIntents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            preferencesRepository.preferences.map { it.appLockEnabled }.distinctUntilChanged().collect(appLock::setEnabled)
        }
        // El splash se queda hasta leer las preferencias, para no mostrar la bienvenida ni los datos por un instante.
        splash.setKeepOnScreenCondition { preferencesRepository.state.value == null || !appLock.isConfigured }
        val openQuickAdd = savedInstanceState == null && intent.isQuickAdd()
        setContent {
            val preferences = preferencesRepository.state.collectAsStateWithLifecycle().value ?: return@setContent
            val locked by appLock.locked.collectAsStateWithLifecycle()
            FinanzasTheme(themeMode = preferences.themeMode) {
                // Surface fija el color de texto por defecto según el fondo, así nunca queda texto negro sobre fondo oscuro.
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AnimatedContent(
                        targetState = preferences.isOnboarded,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
                        label = "onboarding",
                    ) { onboarded ->
                        if (onboarded) {
                            NotificationPermissionEffect(preferencesRepository)
                            FinanzasAppUi(
                                undoManager = undoManager,
                                newIntents = newIntents,
                                openQuickAddOnStart = openQuickAdd,
                            )
                        } else {
                            OnboardingScreen(onFinish = { name -> lifecycleScope.launch { preferencesRepository.setUserName(name) } })
                        }
                    }
                    // La pantalla de bloqueo va encima, así la app debajo no pierde su estado ni los enlaces que lleguen.
                    AnimatedVisibility(visible = locked, enter = EnterTransition.None, exit = fadeOut()) {
                        LockScreen(onUnlock = appLock::unlock)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appLock.onForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) appLock.onBackground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        newIntents.tryEmit(intent)
    }
}

/** True si el intent viene del botón "Gasto rápido" del widget. */
fun Intent?.isQuickAdd(): Boolean = this?.data?.toString() == RendiWidget.QUICK_ADD_URI
