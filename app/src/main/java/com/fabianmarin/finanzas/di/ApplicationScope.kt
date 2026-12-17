package com.fabianmarin.finanzas.di

import javax.inject.Qualifier

/** Corrutinas que deben terminar aunque se cierre la pantalla que las lanzó; viven lo que vive la app. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
