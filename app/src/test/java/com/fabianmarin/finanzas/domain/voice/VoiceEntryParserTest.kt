package com.fabianmarin.finanzas.domain.voice

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceEntryParserTest {

    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val transport = Category(2, "Transporte", "car", 0, TransactionType.EXPENSE)
    private val market = Category(3, "Mercado", "cart", 0, TransactionType.EXPENSE)
    private val salary = Category(10, "Salario", "payments", 0, TransactionType.INCOME)
    private val categories = listOf(food, transport, market, salary)

    @Test
    fun `entiende un gasto con valor en palabras y categoria por palabra clave`() {
        val entry = VoiceEntryParser.parse("Gasté 15 mil en almuerzo", categories)
        assertEquals(15_000_00L, entry.amountCents)
        assertEquals(TransactionType.EXPENSE, entry.type)
        assertEquals(food, entry.category)
        assertEquals("Almuerzo", entry.note)
    }

    @Test
    fun `entiende ingresos y numeros con puntos`() {
        val entry = VoiceEntryParser.parse("me pagaron 400.000 de la semana", categories)
        assertEquals(400_000_00L, entry.amountCents)
        assertEquals(TransactionType.INCOME, entry.type)
        assertEquals(salary, entry.category)
    }

    @Test
    fun `valores dichos en palabras`() {
        fun amount(text: String) = VoiceEntryParser.amountOf(VoiceEntryParser.normalize(text))
        assertEquals(15_000_00L, amount("quince mil"))
        assertEquals(2_500_00L, amount("dos mil quinientos"))
        assertEquals(1_200_000_00L, amount("un millón doscientos mil"))
        assertEquals(1_500_000_00L, amount("un millón y medio"))
        assertEquals(20_000_00L, amount("20k"))
        assertEquals(35_000_00L, amount("treinta y cinco mil pesos"))
        assertEquals(7_500_00L, amount("siete mil y medio"))
        assertNull(amount("almuerzo"))
    }

    @Test
    fun `la categoria por su nombre y el taxi como transporte`() {
        assertEquals(market, VoiceEntryParser.parse("compré 80 mil de mercado", categories).category)
        val taxi = VoiceEntryParser.parse("pagué 12 mil del taxi", categories)
        assertEquals(transport, taxi.category)
        assertEquals("Taxi", taxi.note)
    }
}
