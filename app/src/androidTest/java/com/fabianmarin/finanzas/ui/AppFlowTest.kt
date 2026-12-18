package com.fabianmarin.finanzas.ui

import android.Manifest
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.fabianmarin.finanzas.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Recorre la app como lo haría una persona: bienvenida, gasto rápido y agenda de pagos.
 * Gracias al orquestador cada prueba empieza con la app recién instalada.
 */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                GrantPermissionRule.grant()
            },
        )
        .around(composeRule)

    private fun completeOnboarding(name: String = "Fabián") {
        composeRule.onNode(hasSetTextAction() and hasText("¿Cómo te llamas?")).performTextInput(name)
        // Con el teclado abierto el botón puede quedar tapado: se desplaza hasta él.
        composeRule.onNodeWithText("Empezar").performScrollTo().performClick()
        waitForText("Hola, $name 👋")
    }

    /**
     * Toca un botón aunque el teclado lo tape: usa la acción de accesibilidad en vez de un toque en pantalla.
     * Cerrar el teclado con Espresso falla en el emulador de CI cuando otra ventana del sistema tiene el foco.
     */
    private fun SemanticsNodeInteraction.clickBehindKeyboard() {
        performSemanticsAction(SemanticsActions.OnClick)
    }

    /** Espera un texto; si no aparece, el error incluye el árbol de la pantalla para ver qué había. */
    private fun waitForText(text: String, substring: Boolean = false) {
        try {
            composeRule.waitUntil(TIMEOUT) { composeRule.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty() }
        } catch (error: ComposeTimeoutException) {
            throw AssertionError("No apareció \"$text\". Pantalla:\n" + composeRule.onRoot().printToString(), error)
        }
    }

    @Test
    fun laBienvenidaPideElNombreYSaludaEnElInicio() {
        composeRule.onNodeWithText("Bienvenido a Rendi").assertIsDisplayed()
        completeOnboarding()
        composeRule.onNodeWithText("Balance del mes").assertIsDisplayed()
    }

    @Test
    fun elGastoRapidoRegistraUnGasto() {
        completeOnboarding()
        composeRule.onNodeWithContentDescription("Gasto rápido").performClick()
        composeRule.onNodeWithText("Registro rápido").assertIsDisplayed()
        "25000".forEach { digit -> composeRule.onNodeWithContentDescription(digit.toString()).performClick() }
        composeRule.onNodeWithContentDescription("Monto").assertTextEquals("$ 25.000")
        composeRule.onAllNodesWithText("Guardar").onFirst().performClick()

        waitForText("25.000", substring = true)
    }

    @Test
    fun laAgendaMuestraUnPagoNuevoYCuantoFalta() {
        completeOnboarding()
        composeRule.onNodeWithText("Pagos").performClick()
        composeRule.onNodeWithText("No tienes pagos agendados").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Agendar pago").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("¿Qué vas a pagar?")).performTextInput("Arriendo")
        composeRule.onNode(hasSetTextAction() and hasText("Valor")).performTextInput("800000")
        composeRule.onNodeWithText("Guardar").clickBehindKeyboard()

        waitForText("Arriendo")
        // Sin ingresos registrados no alcanza: debe indicar cuánto falta.
        composeRule.onNodeWithText("Te faltan").assertIsDisplayed()
    }

    @Test
    fun miTrabajoCalculaLoDeLaSemanaConLaTarifaPorDia() {
        completeOnboarding()
        composeRule.onNodeWithText("Mi trabajo").performScrollTo().performClick()
        composeRule.onNodeWithText("¿Te pagan por día?").assertIsDisplayed()

        composeRule.onNodeWithText("Configurar mi trabajo").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("¿Cuánto te pagan por día?")).performTextInput("80000")
        composeRule.onNodeWithText("Guardar").clickBehindKeyboard()

        // La tarjeta de la semana muestra los días que cuentan por la tarifa.
        waitForText("× $ 80.000", substring = true)
        composeRule.onNodeWithText("Toca un día para marcar si trabajaste o no.", substring = true).assertIsDisplayed()

        // El resumen del año muestra los meses.
        composeRule.onNodeWithContentDescription("Resumen del año").performClick()
        waitForText("Mes a mes")
    }

    @Test
    fun meAlcanzaRespondeAntesDeComprar() {
        completeOnboarding()
        // La herramienta queda más abajo en la lista del inicio: se desplaza la lista hasta ella.
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("¿Me alcanza?"))
        composeRule.onNodeWithText("¿Me alcanza?").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("¿Cuánto cuesta?")).performTextInput("50000")

        // Sin plata en las cuentas no alcanza y dice cuánto falta.
        waitForText("No te alcanza: te faltan", substring = true)
    }

    @Test
    fun unGastoAMediasQuedaComoDeuda() {
        completeOnboarding()
        composeRule.onNodeWithText("Historial").performClick()
        composeRule.onNodeWithContentDescription("Nuevo movimiento").performClick()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("30000")
        composeRule.onNodeWithText("Alimentación").performScrollTo().performClick()

        composeRule.onNode(isToggleable()).performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText("¿Con quién?")).performScrollTo().performTextInput("Ana")
        waitForText("Te deben $ 15.000", substring = true)
        composeRule.onNodeWithText("Guardar movimiento").clickBehindKeyboard()

        waitForText("Ana te debe $ 15.000", substring = true)
    }

    private companion object {
        // El emulador de CI corre sin aceleración gráfica: el primer arranque con la base de datos nueva puede tardar.
        const val TIMEOUT = 15_000L
    }
}
