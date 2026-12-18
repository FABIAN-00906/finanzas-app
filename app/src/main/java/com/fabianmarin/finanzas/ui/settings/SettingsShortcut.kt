package com.fabianmarin.finanzas.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Pantallas de administración que se abren desde los ajustes, en el orden en que se muestran. */
enum class SettingsShortcut(val icon: ImageVector, val title: String, val subtitle: String) {
    WORK(Icons.Filled.Work, "Mi trabajo", "Tu pago por día, semana a semana y del mes."),
    DEBTS(Icons.Filled.Handshake, "Me deben y debo", "Préstamos y fiados con sus abonos."),
    ACCOUNTS(Icons.Filled.AccountBalanceWallet, "Cuentas y bolsillos", "Efectivo, Nequi, banco y transferencias."),
    GOALS(Icons.Filled.Savings, "Metas de ahorro", "Aparta plata para lo que quieres lograr."),
    RECURRING(Icons.Filled.EventRepeat, "Movimientos fijos", "Salario, arriendo y suscripciones automáticos."),
    CATEGORIES(Icons.Filled.Category, "Categorías", "Crea, edita u oculta tus categorías."),
    BACKUP(Icons.Filled.CloudUpload, "Copia de seguridad", "Guarda, restaura o exporta a Excel."),
}
