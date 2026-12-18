package com.fabianmarin.finanzas.domain.debts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SplitExpenseTest {

    @Test
    fun aMediasLaOtraPersonaDebeLaMitad() {
        assertEquals(40_000_00L, SplitExpense.othersShare(80_000_00L, 2))
        assertEquals("Almuerzo (a medias)", SplitExpense.debtNote("Almuerzo", 2))
    }

    @Test
    fun entreVariosSeRedondeaAlPeso() {
        // $25.000 entre 3: cada uno pone $8.333,33 y los otros dos deben $16.666,67 -> $16.667.
        assertEquals(16_667_00L, SplitExpense.othersShare(25_000_00L, 3))
        assertEquals("Pizza (dividido entre 3)", SplitExpense.debtNote("Pizza", 3))
    }

    @Test
    fun noSeDivideEntreUnaSolaPersona() {
        assertThrows(IllegalArgumentException::class.java) { SplitExpense.othersShare(10_000_00L, 1) }
    }
}
