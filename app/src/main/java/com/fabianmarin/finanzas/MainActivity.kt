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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.ui.FinanzasAppUi
import com.fabianmarin.finanzas.ui.onboarding.OnboardingScreen
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencesRepository = (application as FinanzasApp).container.userPreferencesRepository
        setContent {
            val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle()
            FinanzasTheme(themeMode = preferences.themeMode) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    AnimatedContent(
                        targetState = preferences.isOnboarded,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
                        label = "onboarding",
                    ) { onboarded ->
                        if (onboarded) {
                            FinanzasAppUi()
                        } else {
                            OnboardingScreen(onFinish = preferencesRepository::setUserName)
                        }
                    }
                }
            }
        }
    }
}
