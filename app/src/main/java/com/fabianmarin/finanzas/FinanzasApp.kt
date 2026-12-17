package com.fabianmarin.finanzas

import android.app.Application
import com.fabianmarin.finanzas.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Punto de entrada de la aplicación: crea el contenedor de dependencias y precarga las categorías. */
class FinanzasApp : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applicationScope.launch { container.categoryRepository.ensureDefaults() }
    }
}
