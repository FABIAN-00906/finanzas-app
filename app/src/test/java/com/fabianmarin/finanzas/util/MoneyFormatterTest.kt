package com.fabianmarin.finanzas.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun `formatea montos enteros sin decimales`() {
        assertEquals("$ 12.345", MoneyFormatter.format(1_234_500))
        assertEquals("$ 0", MoneyFormatter.format(0))
    }

    @Test
    fun `formatea montos con decimales`() {
        assertEquals("$ 1.500,50", MoneyFormatter.format(150_050))
    }

    @Test
    fun `formatea con signo`() {
        assertEquals("+$ 50.000", MoneyFormatter.formatSigned(5_000_000, positive = true))
        assertEquals("-$ 20.000", MoneyFormatter.formatSigned(2_000_000, positive = false))
    }

    @Test
    fun `solo muestra signo cuando el monto es negativo`() {
        assertEquals("$ 50.000", MoneyFormatter.formatSignedIfNegative(5_000_000))
        assertEquals("-$ 20.000", MoneyFormatter.formatSignedIfNegative(-2_000_000))
    }

    @Test
    fun `formato compacto para graficos`() {
        assertEquals("$ 850 mil", MoneyFormatter.formatCompact(85_000_000))
        assertEquals("$ 1,2 M", MoneyFormatter.formatCompact(120_000_000))
        assertEquals("$ 500", MoneyFormatter.formatCompact(50_000))
    }

    @Test
    fun `interpreta montos escritos por el usuario`() {
        assertEquals(2_500_000L, MoneyFormatter.parseToCents("25000"))
        assertEquals(2_500_000L, MoneyFormatter.parseToCents("25.000"))
        assertEquals(2_500_050L, MoneyFormatter.parseToCents("25000,50"))
        assertEquals(2_500_050L, MoneyFormatter.parseToCents("25.000,50"))
        assertEquals(2_500_050L, MoneyFormatter.parseToCents("25000.50"))
        assertEquals(1_200_000_000L, MoneyFormatter.parseToCents("12.000.000"))
    }

    @Test
    fun `rechaza montos invalidos`() {
        assertNull(MoneyFormatter.parseToCents(""))
        assertNull(MoneyFormatter.parseToCents("abc"))
        assertNull(MoneyFormatter.parseToCents("0"))
        assertNull(MoneyFormatter.parseToCents("-100"))
        assertNull(MoneyFormatter.parseToCents("10,555"))
    }

    @Test
    fun `genera texto editable desde centavos`() {
        assertEquals("25500", MoneyFormatter.toEditableText(2_550_000))
        assertEquals("25500,5", MoneyFormatter.toEditableText(2_550_050))
    }
}
