package com.fabianmarin.finanzas.domain.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Decide cuándo pedir la huella. Se bloquea al abrir la app y al volver a ella después de
 * [graceMillis] en segundo plano; un vistazo rápido a otra app no obliga a desbloquear de nuevo.
 */
class AppLock(
    private val clock: () -> Long,
    private val graceMillis: Long = GRACE_MILLIS,
) {
    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private var enabled: Boolean? = null

    /** False hasta leer la preferencia; la app mantiene el splash mientras tanto. */
    val isConfigured: Boolean get() = enabled != null
    private var backgroundSince: Long? = null

    /**
     * Aplica la preferencia guardada. La primera vez (arranque en frío) bloquea si está activo;
     * si el usuario lo activa estando dentro de la app no se bloquea, porque ya está ahí.
     */
    fun setEnabled(enabled: Boolean) {
        val firstTime = this.enabled == null
        this.enabled = enabled
        if (!enabled) {
            _locked.value = false
            backgroundSince = null
        } else if (firstTime) {
            _locked.value = true
        }
    }

    /** Si ya está bloqueada no hace falta medir: al volver seguirá pidiendo la huella. */
    fun onBackground() {
        if (enabled == true && !_locked.value && backgroundSince == null) backgroundSince = clock()
    }

    fun onForeground() {
        val since = backgroundSince ?: return
        backgroundSince = null
        if (enabled == true && clock() - since >= graceMillis) _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }

    companion object {
        const val GRACE_MILLIS = 30_000L
    }
}
