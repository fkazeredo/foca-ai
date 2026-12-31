package com.fksoftwares.focaai

import android.accessibilityservice.AccessibilityService
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.tour.Passos
import com.fksoftwares.focaai.adapter.`in`.ui.tour.TourTela
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TourTest {
    @get:Rule val tela = createComposeRule()
    private val textos = InstrumentationRegistry.getInstrumentation().targetContext
    private var saiu by mutableStateOf(false)

    private fun abrir(letra: Float = 1f) =
        tela.setContent {
            val densidade = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(densidade, letra)) {
                TemaFoca(Preferencias.iniciais().comTema(Preferencias.Tema.CLARO)) {
                    TourTela { saiu = true }
                }
            }
        }

    private fun aparece(texto: String) =
        tela.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()

    /** O passo só está certo quando a mão acha a peça de que o texto fala. */
    private fun esperarPasso(indice: Int) =
        tela.waitUntil(20_000) {
            aparece(textos.getString(Passos[indice].titulo)) &&
                tela.onAllNodesWithTag("mao").fetchSemanticsNodes().isNotEmpty()
        }

    private fun tocar(texto: String) = tela.onNodeWithText(texto).performClick()

    @Test
    fun daParaIrAteOFimEVoltarAteOComeco() {
        abrir()
        for (indice in Passos.indices) {
            esperarPasso(indice)
            tela.waitForIdle()
            fotografar("tour-%02d".format(indice + 1))
            assertEquals("", tela.defeitosDeLayout().distinct().joinToString("\n"))
            tocar("Avançar")
        }
        tela.waitUntil(20_000) { aparece("Agora é com você") }
        fotografar("tour-fim")
        for (indice in Passos.indices.reversed()) {
            tocar("Voltar")
            esperarPasso(indice)
        }
        assertTrue(!aparece("Voltar"))
        assertTrue(!saiu)
    }

    @Test
    fun nadaAndaSozinhoESairFechaNaHora() {
        abrir()
        tocar("Avançar")
        esperarPasso(1)
        Thread.sleep(8_000)
        tela.mainClock.advanceTimeBy(120_000)
        esperarPasso(1)
        tocar("Sair")
        tela.waitUntil(20_000) { saiu }
    }

    @Test
    fun oGestoDeVoltarRetornaUmPassoENoPrimeiroFecha() {
        abrir()
        esperarPasso(0)
        tocar("Avançar")
        esperarPasso(1)
        voltarDoAparelho()
        esperarPasso(0)
        assertTrue(!saiu)
        voltarDoAparelho()
        tela.waitUntil(20_000) { saiu }
    }

    @Test
    fun comLetraDobradaOsBotoesContinuamNaTela() {
        abrir(letra = 2f)
        for (indice in Passos.indices) {
            tela.waitUntil(20_000) { aparece(textos.getString(Passos[indice].titulo)) }
            tocar("Avançar")
        }
        tela.waitUntil(20_000) { aparece("Agora é com você") }
        tela.onNodeWithText("Concluir").performScrollTo().performClick()
        tela.waitUntil(20_000) { saiu }
    }

    private fun voltarDoAparelho() {
        InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }
}
