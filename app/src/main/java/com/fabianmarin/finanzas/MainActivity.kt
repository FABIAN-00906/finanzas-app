package com.fabianmarin.finanzas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.fabianmarin.finanzas.notifications.NotificationPermissionEffect
import com.fabianmarin.finanzas.ui.FinanzasAppUi
import com.fabianmarin.finanzas.ui.onboarding.OnboardingScreen
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.widget.RendiWidget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Enlaces que llegan con la app ya abierta (singleTop): notificaciones y el botón del widget. */
    private val newIntents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FinanzasApp).container
        val preferencesRepository = container.userPreferencesRepository
        // El splash se queda hasta leer las preferencias, para no mostrar la bienvenida por un instante.
        splash.setKeepOnScreenCondition { preferencesRepository.state.value == null }
        val openQuickAdd = savedInstanceState == null && intent.isQuickAdd()
        setContent {
            val preferences = preferencesRepository.state.collectAsStateWithLifecycle().value ?: return@setContent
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
                                undoManager = container.undoManager,
                                newIntents = newIntents,
                                openQuickAddOnStart = openQuickAdd,
                            )
                        } else {
                            OnboardingScreen(onFinish = { name -> lifecycleScope.launch { preferencesRepository.setUserName(name) } })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        newIntents.tryEmit(intent)
    }
}

/** True si el intent viene del botón "Gasto rápido" del widget. */
fun Intent?.isQuickAdd(): Boolean = this?.data?.toString() == RendiWidget.QUICK_ADD_URI
