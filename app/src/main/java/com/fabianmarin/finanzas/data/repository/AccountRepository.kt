package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.AccountDao
import com.fabianmarin.finanzas.data.local.entity.AccountEntity
import com.fabianmarin.finanzas.data.local.entity.TransferEntity
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.accounts.Transfer
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AccountRepository @Inject constructor(private val dao: AccountDao) {

    fun observeAccounts(): Flow<List<Account>> = dao.observeWithBalances().map { rows -> rows.map { it.toDomain() } }

    /** Plata disponible en total: lo que suman todas las cuentas. */
    fun observeTotalBalance(): Flow<Long> = dao.observeTotalBalance()

    /** Plata total que había al empezar el día [date]. */
    fun observeTotalBalanceBefore(date: LocalDate): Flow<Long> = dao.observeTotalBalanceBefore(date.toEpochDay())

    fun observeRecentTransfers(limit: Int = 20): Flow<List<Transfer>> =
        dao.observeRecentTransfers(limit).map { rows -> rows.map { it.toDomain() } }

    /**
     * Cuenta que se usa cuando no se elige otra. Si todas están archivadas crea una "Principal" nueva
     * (con id autogenerado: la original puede seguir existiendo archivada).
     */
    suspend fun defaultAccountId(): Long = dao.defaultAccountId() ?: dao.upsert(DEFAULT_ACCOUNT.copy(id = 0))

    /** Crea la cuenta principal en una instalación nueva. */
    suspend fun ensureDefault() {
        if (dao.count() == 0) dao.upsert(DEFAULT_ACCOUNT)
    }

    suspend fun save(id: Long?, name: String, iconKey: String, color: Long, initialBalanceCents: Long) {
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            AccountEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                iconKey = iconKey,
                color = color,
                initialBalanceCents = initialBalanceCents,
                archived = existing?.archived ?: false,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)

    /** Borra la cuenta solo si no tiene movimientos; si los tiene, hay que archivarla. */
    suspend fun delete(id: Long): Boolean {
        if (dao.countMovements(id) > 0) return false
        dao.deleteById(id)
        return true
    }

    suspend fun transfer(fromId: Long, toId: Long, amountCents: Long, date: LocalDate, note: String) {
        dao.insertTransfer(
            TransferEntity(
                fromAccountId = fromId,
                toAccountId = toId,
                amountCents = amountCents,
                epochDay = date.toEpochDay(),
                note = note.trim(),
            ),
        )
    }

    suspend fun deleteTransfer(id: Long) = dao.deleteTransfer(id)

    companion object {
        /** Debe coincidir con la cuenta que crea la migración 4→5. */
        val DEFAULT_ACCOUNT = AccountEntity(
            id = 1,
            name = "Principal",
            iconKey = "wallet",
            color = 0xFF6366F1,
            initialBalanceCents = 0,
        )
    }
}
