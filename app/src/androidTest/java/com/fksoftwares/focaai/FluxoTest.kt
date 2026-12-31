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
            app.onNodeWithText("Pular").performScrollTo().performClick()
        app.onNodeWithText("Adicionar").performScrollTo().performClick()
        app.onNodeWithText("Título").performScrollTo().performTextInput("Separar material")
        app.onNodeWithText("Salvar").performScrollTo().performClick()
        app.onNodeWithText("Separar material").assertExists()
        app.onNodeWithText("Um minuto").performScrollTo().performClick()
        app.onNodeWithText("Comprar algo").performScrollTo().performClick()
        app.onNodeWithText("Já estava nos seus planos?").assertExists()
    }
}
