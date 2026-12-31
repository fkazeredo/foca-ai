package com.fksoftwares.focaai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.tour.TourTela
import com.fksoftwares.focaai.domain.preferencia.Preferencias
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TourTest {
    @get:Rule val tela = createComposeRule()
    private var saiu = false

    private fun abrir() {
        tela.mainClock.autoAdvance = false
        tela.setContent {
            TemaFoca(Preferencias.iniciais().comTema(Preferencias.Tema.CLARO)) {
                TourTela { saiu = true }
            }
        }
    }

    private fun apareceu(texto: String) =
        tela.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun oTourAndaSozinhoAteOFimMostrandoAsTelas() {
        abrir()
        val esperados = CenasDoTour.toMutableList()
        repeat(1900) {
            tela.mainClock.advanceTimeBy(100)
            val proximo = esperados.firstOrNull() ?: return@repeat
            if (apareceu(proximo)) {
                tela.mainClock.advanceTimeBy(700)
                fotografar("tour-%02d".format(CenasDoTour.size - esperados.size + 1))
                esperados.removeAt(0)
            }
        }
        assertTrue("faltou mostrar: $esperados", esperados.isEmpty())
        tela.onNodeWithText("Começar a usar").assertIsDisplayed().performClick()
        assertTrue(saiu)
    }

    @Test
    fun pausarSeguraACenaEAvancarSegue() {
        abrir()
        tela.mainClock.advanceTimeBy(1000)
        tela.onNodeWithContentDescription("Pausar o tour").performClick()
        tela.mainClock.advanceTimeBy(60_000)
        assertTrue(apareceu(CenasDoTour[0]))
        tela.onNodeWithText("Avançar").performClick()
        tela.mainClock.advanceTimeBy(2500)
        assertTrue(apareceu(CenasDoTour[1]))
    }
}

/** O que precisa aparecer, na ordem. */
private val CenasDoTour =
    listOf(
        "Tudo começa neste botão",
        "Escreva do seu jeito",
        "O tipo aparece sozinho",
        "Pronto para salvar",
        "Já está no seu dia",
        "O cartão azul responde “e agora?”",
        "Um toque para começar",
        "Cinco minutos já bastam",
        "O tempo está correndo",
        "Lembrou de outra coisa?",
        "Agora a Agenda",
        "Seu dia hora a hora",
        "E o que você já fez?",
        "Um resumo da sua semana",
        "O que se repete fica aqui",
        "Cada rotina tem seus dias",
        "Precisa de um empurrão?",
        "Agora é com você",
    )
