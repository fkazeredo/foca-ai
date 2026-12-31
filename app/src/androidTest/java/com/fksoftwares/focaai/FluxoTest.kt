package com.fksoftwares.focaai

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.fksoftwares.focaai.adapter.ui.MainActivity
import org.junit.Rule
import org.junit.Test

class FluxoTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturaRetomadaEPausa() {
        app.waitUntil(15000) {
            app.onAllNodesWithText("Pular").fetchSemanticsNodes().isNotEmpty() ||
                app.onAllNodesWithText("Adicionar").fetchSemanticsNodes().isNotEmpty()
        }
        if (app.onAllNodesWithText("Pular").fetchSemanticsNodes().isNotEmpty())
            app.onNodeWithText("Pular").performClick()
        app.onNodeWithText("Adicionar").performClick()
        app.onNodeWithText("Título").performScrollTo().performTextInput("Separar material")
        app.onNodeWithText("Salvar").performClick()
        app.onNodeWithText("Separar material").assertExists()
        app.onNodeWithText("Um minuto").performClick()
        app.onNodeWithText("Comprar algo").performClick()
        app.onNodeWithText("Já estava nos seus planos?").assertExists()
    }
}
