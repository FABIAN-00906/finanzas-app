package com.fabianmarin.finanzas.ui.undo

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UndoManagerTest {

    @Test
    fun `el aviso llega a quien escucha y deshacer ejecuta la accion`() = runTest {
        val manager = UndoManager(backgroundScope)
        var undone = false
        val received = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            val event = manager.events.first()
            assertEquals("Movimiento eliminado", event.message)
            manager.undo(event)
        }

        manager.offer("Movimiento eliminado") { undone = true }
        advanceUntilIdle()

        assertTrue(received.isCompleted)
        assertTrue(undone)
    }

    @Test
    fun `deshacer sigue aunque quien mostraba el aviso ya no exista`() = runTest {
        val manager = UndoManager(backgroundScope)
        var undone = false
        lateinit var event: UndoEvent
        val screen = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { event = manager.events.first() }
        manager.offer("Pago marcado") { undone = true }
        screen.cancel()

        manager.undo(event)
        advanceUntilIdle()

        assertTrue(undone)
    }
}
