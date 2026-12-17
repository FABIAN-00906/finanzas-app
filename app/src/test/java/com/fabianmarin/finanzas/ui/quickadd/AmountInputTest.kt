package com.fabianmarin.finanzas.ui.quickadd

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountInputTest {

    private fun type(vararg keys: AmountKey): String = keys.fold("") { text, key -> AmountInput.apply(text, key) }

    private fun digits(value: String): Array<AmountKey> =
        value.map { if (it == ',') AmountKey.Decimal else AmountKey.Digit(it.digitToInt()) }.toTypedArray()

    @Test
    fun `escribe digitos y quita ceros a la izquierda`() {
        assertEquals("25000", type(*digits("025000")))
    }

    @Test
    fun `una sola coma y maximo dos decimales`() {
        assertEquals("12,5", type(*digits("12,5"), AmountKey.Decimal))
        assertEquals("12,55", type(*digits("12,559")))
    }

    @Test
    fun `la coma al inicio agrega un cero`() {
        assertEquals("0,5", type(AmountKey.Decimal, AmountKey.Digit(5)))
    }

    @Test
    fun `borrar quita el ultimo caracter y limpiar deja vacio`() {
        assertEquals("2", type(*digits("25"), AmountKey.Delete))
        assertEquals("", type(*digits("25,5"), AmountKey.Clear))
        assertEquals("", type(AmountKey.Delete))
    }

    @Test
    fun `hay tope de digitos enteros`() {
        assertEquals("9".repeat(AmountInput.MAX_INTEGER_DIGITS), type(*digits("9".repeat(AmountInput.MAX_INTEGER_DIGITS + 3))))
    }

    @Test
    fun `se muestra con puntos de miles`() {
        assertEquals("0", AmountInput.display(""))
        assertEquals("950", AmountInput.display("950"))
        assertEquals("1.234.567,5", AmountInput.display("1234567,5"))
        assertEquals("25.000,", AmountInput.display("25000,"))
    }
}
