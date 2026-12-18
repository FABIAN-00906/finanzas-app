package com.fabianmarin.finanzas.util

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Abre WhatsApp con el mensaje listo para elegir a quién mandarlo. El enlace wa.me funciona sin saber el número
 * y, si WhatsApp no está instalado, abre la página en el navegador.
 */
fun whatsAppIntent(message: String): Intent = Intent(Intent.ACTION_VIEW, "https://wa.me/?text=${Uri.encode(message)}".toUri())
