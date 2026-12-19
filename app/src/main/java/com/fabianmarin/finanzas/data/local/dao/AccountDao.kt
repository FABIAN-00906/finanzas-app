package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.AccountBalanceRow
import com.fabianmarin.finanzas.data.local.entity.AccountEntity
import com.fabianmarin.finanzas.data.local.entity.TransferEntity
import com.fabianmarin.finanzas.data.local.entity.TransferRow
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    /** Cuentas con su saldo: inicial + ingresos − gastos − transferencias enviadas + recibidas. */
    @Query(
        """
        SELECT a.id, a.name, a.icon_key, a.color, a.initial_balance_cents, a.archived,
            a.initial_balance_cents
            + COALESCE((SELECT SUM(CASE WHEN t.type = 'INCOME' THEN t.amount_cents ELSE -t.amount_cents END)
                        FROM transactions t WHERE t.account_id = a.id), 0)
            - COALESCE((SELECT SUM(amount_cents) FROM transfers WHERE from_account_id = a.id), 0)
            + COALESCE((SELECT SUM(amount_cents) FROM transfers WHERE to_account_id = a.id), 0)
            AS balance_cents
        FROM accounts a
        ORDER BY a.archived, a.id
        """,
    )
    fun observeWithBalances(): Flow<List<AccountBalanceRow>>

    /** Plata total de todas las cuentas (las transferencias se anulan entre sí). */
    @Query(
        """
        SELECT COALESCE((SELECT SUM(initial_balance_cents) FROM accounts), 0)
            + COALESCE((SELECT SUM(CASE WHEN type = 'INCOME' THEN amount_cents ELSE -amount_cents END) FROM transactions), 0)
        """,
    )
    fun observeTotalBalance(): Flow<Long>

    /** Plata total que había al empezar el día [epochDay]: sin los movimientos de ese día en adelante. */
    @Query(
        """
        SELECT COALESCE((SELECT SUM(initial_balance_cents) FROM accounts), 0)
            + COALESCE((
                SELECT SUM(CASE WHEN type = 'INCOME' THEN amount_cents ELSE -amount_cents END)
                FROM transactions WHERE epoch_day < :epochDay
            ), 0)
        """,
    )
    fun observeTotalBalanceBefore(epochDay: Long): Flow<Long>

    @Query(
        """
        SELECT tr.id, tr.from_account_id, f.name AS from_name, tr.to_account_id, t.name AS to_name,
            tr.amount_cents, tr.epoch_day, tr.note
        FROM transfers tr
        INNER JOIN accounts f ON f.id = tr.from_account_id
        INNER JOIN accounts t ON t.id = tr.to_account_id
        ORDER BY tr.epoch_day DESC, tr.created_at DESC
        LIMIT :limit
        """,
    )
    fun observeRecentTransfers(limit: Int): Flow<List<TransferRow>>

    /** Cuenta por defecto para movimientos nuevos: la primera que no esté archivada. */
    @Query("SELECT id FROM accounts WHERE archived = 0 ORDER BY id LIMIT 1")
    suspend fun defaultAccountId(): Long?

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(account: AccountEntity): Long

    @Query("UPDATE accounts SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM transactions WHERE account_id = :id)
            + (SELECT COUNT(*) FROM transfers WHERE from_account_id = :id OR to_account_id = :id)
        """,
    )
    suspend fun countMovements(id: Long): Int

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insertTransfer(transfer: TransferEntity): Long

    @Query("DELETE FROM transfers WHERE id = :id")
    suspend fun deleteTransfer(id: Long)
}
