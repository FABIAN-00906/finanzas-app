package com.fabianmarin.finanzas.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Recorre lo que más usa una persona: abrir la app, el inicio, el historial, la agenda,
 * el presupuesto y el análisis. Se ejecuta con `./gradlew :app:generateBaselineProfile`.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        val packageName = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: error("Falta el argumento targetAppId; ejecuta la tarea generateBaselineProfile")

        rule.collect(packageName = packageName, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()

            // La primera vez la app pide el nombre; en las siguientes vueltas ya entra directo al inicio.
            device.findObject(By.clazz("android.widget.EditText"))?.let { field ->
                field.text = "Fabián"
                device.findObject(By.text("Empezar"))?.click()
            }
            device.wait(Until.hasObject(By.textContains("Hola")), TIMEOUT)

            listOf("Historial", "Pagos", "Presupuesto", "Análisis", "Inicio").forEach { tab ->
                device.findObject(By.text(tab))?.click()
                device.waitForIdle()
            }
        }
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
