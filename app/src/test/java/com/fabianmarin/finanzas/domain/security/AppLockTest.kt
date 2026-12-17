package com.fabianmarin.finanzas.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {

    private var now = 0L
    private val lock = AppLock(clock = { now }, graceMillis = 30_000)

    @Test
    fun `al abrir la app con el bloqueo activo pide la huella`() {
        lock.setEnabled(true)
        assertTrue(lock.locked.value)
        lock.unlock()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `sin bloqueo nunca pide la huella`() {
        lock.setEnabled(false)
        lock.onBackground()
        now += 60_000
        lock.onForeground()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `activarlo dentro de la app no bloquea de inmediato`() {
        lock.setEnabled(false)
        lock.setEnabled(true)
        assertFalse(lock.locked.value)
    }

    @Test
    fun `volver antes del margen no bloquea`() {
        lock.setEnabled(true)
        lock.unlock()
        lock.onBackground()
        now += 29_999
        lock.onForeground()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `volver después del margen bloquea`() {
        lock.setEnabled(true)
        lock.unlock()
        lock.onBackground()
        now += 30_000
        lock.onForeground()
        assertTrue(lock.locked.value)
    }

    @Test
    fun `el margen cuenta desde la primera salida`() {
        lock.setEnabled(true)
        lock.unlock()
        lock.onBackground()
        now += 20_000
        lock.onBackground()
        now += 15_000
        lock.onForeground()
        assertTrue(lock.locked.value)
    }

    @Test
    fun `salir estando bloqueada no reinicia el margen`() {
        lock.setEnabled(true)
        lock.onBackground()
        now += 60_000
        lock.onForeground()
        lock.unlock()
        lock.onBackground()
        now += 1_000
        lock.onForeground()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `solo queda configurado al leer la preferencia`() {
        assertFalse(lock.isConfigured)
        lock.setEnabled(false)
        assertTrue(lock.isConfigured)
    }

    @Test
    fun `desactivarlo quita el bloqueo pendiente`() {
        lock.setEnabled(true)
        lock.setEnabled(false)
        assertFalse(lock.locked.value)
    }
}
