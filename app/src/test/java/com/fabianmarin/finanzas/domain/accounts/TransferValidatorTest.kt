package com.fabianmarin.finanzas.domain.accounts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferValidatorTest {

    @Test
    fun `una transferencia valida no tiene errores`() {
        assertNull(TransferValidator.validate(1, 2, 10_000_00))
    }

    @Test
    fun `no se puede transferir a la misma cuenta ni sin elegir cuentas`() {
        assertEquals(TransferError.SAME_ACCOUNT, TransferValidator.validate(1, 1, 100))
        assertEquals(TransferError.SAME_ACCOUNT, TransferValidator.validate(null, 2, 100))
    }

    @Test
    fun `el monto debe ser mayor que cero`() {
        assertEquals(TransferError.INVALID_AMOUNT, TransferValidator.validate(1, 2, 0))
        assertEquals(TransferError.INVALID_AMOUNT, TransferValidator.validate(1, 2, null))
    }
}
