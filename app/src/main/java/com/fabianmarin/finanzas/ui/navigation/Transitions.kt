package com.fabianmarin.finanzas.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy

/**
 * Transiciones entre pantallas:
 * - Entre pestañas de la barra inferior la pantalla nueva entra deslizándose hacia el lado de la pestaña
 *   (izquierda o derecha) y la anterior se desvanece.
 * - Al abrir una pantalla de detalle entra desde la derecha y la de atrás se corre un poco y se encoge,
 *   como una tarjeta que se apila. Al volver pasa lo contrario.
 */
internal object Transitions {
    private const val DURATION = 380
    private const val FADE_OUT = 160
    private const val PARALLAX = 4

    private fun NavBackStackEntry.tabIndex(): Int = TopLevelDestination.entries.indexOfFirst { tab ->
        destination.hierarchy.any { it.route == tab.route }
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs(): Pair<Int, Int>? {
        val from = initialState.tabIndex()
        val to = targetState.tabIndex()
        return if (from >= 0 && to >= 0) from to to else null
    }

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        val tabs = betweenTabs()
        if (tabs != null) {
            val direction = if (tabs.second > tabs.first) 1 else -1
            slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { direction * it / 5 } +
                fadeIn(tween(DURATION, delayMillis = FADE_OUT / 2, easing = LinearOutSlowInEasing))
        } else {
            slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(DURATION / 2))
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (betweenTabs() != null) {
            fadeOut(tween(FADE_OUT))
        } else {
            slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / PARALLAX } +
                scaleOut(tween(DURATION), targetScale = 0.94f) + fadeOut(tween(DURATION))
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (betweenTabs() != null) {
            enter(this)
        } else {
            slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / PARALLAX } +
                scaleIn(tween(DURATION), initialScale = 0.94f) + fadeIn(tween(DURATION))
        }
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (betweenTabs() != null) {
            fadeOut(tween(FADE_OUT))
        } else {
            slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(DURATION))
        }
    }
}
