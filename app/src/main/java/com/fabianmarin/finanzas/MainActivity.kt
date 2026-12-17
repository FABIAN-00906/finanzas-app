package com.fabianmarin.finanzas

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.notifications.NotificationPermissionEffect
import com.fabianmarin.finanzas.ui.FinanzasAppUi
import com.fabianmarin.finanzas.ui.onboarding.OnboardingScreen
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FinanzasApp).container
        val preferencesRepository = container.userPreferencesRepository
        setContent {
            val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle()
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
                            FinanzasAppUi(undoManager = container.undoManager)
                        } else {
                            OnboardingScreen(onFinish = preferencesRepository::setUserName)
                        }
                    }
                }
            }
        }
    }
}
