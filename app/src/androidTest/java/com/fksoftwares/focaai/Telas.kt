package com.fksoftwares.focaai

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue

/** Guarda a tela como imagem para conferência visual e recusa tela vazia. */
fun fotografar(nome: String) {
    val prazo = System.currentTimeMillis() + 5_000
    while (coresNaTela() <= 12) {
        assertTrue("$nome ficou vazia", System.currentTimeMillis() < prazo)
        Thread.sleep(100)
    }
    comando("mkdir -p /sdcard/telas")
    comando("screencap -p /sdcard/telas/$nome.png")
}

private fun coresNaTela(): Int {
    val foto = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
    val copia = foto.copy(Bitmap.Config.ARGB_8888, false)
    val vistas = mutableSetOf<Int>()
    for (y in copia.height / 8 until copia.height * 7 / 8 step 3)
        for (x in 0 until copia.width step 3) vistas += copia.getPixel(x, y)
    return vistas.size
}

fun comando(texto: String) {
    val automacao = InstrumentationRegistry.getInstrumentation().uiAutomation
    ParcelFileDescriptor.AutoCloseInputStream(automacao.executeShellCommand(texto)).use {
        it.readBytes()
    }
}

/** Textos cortados e alvos de toque pequenos na tela atual. */
fun ComposeTestRule.defeitosDeLayout(): List<String> {
    val defeitos = mutableListOf<String>()
    onAllNodes(isRoot()).fetchSemanticsNodes().forEach { raiz -> visitar(raiz, defeitos) }
    return defeitos
}

private fun visitar(no: SemanticsNode, defeitos: MutableList<String>) {
    val densidade = no.layoutInfo.density.density
    val textos = mutableListOf<TextLayoutResult>()
    no.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(textos)
    textos.filter(::cortado).forEach {
        defeitos += "texto cortado: ${it.layoutInput.text}"
    }
    if (no.config.getOrNull(SemanticsActions.OnClick) != null) {
        val largura = no.touchBoundsInRoot.width / densidade
        val altura = no.touchBoundsInRoot.height / densidade
        val visivel = no.boundsInRoot.height > 0 && no.boundsInRoot.width > 0
        val inteiro = no.size.height / densidade
        if (visivel && !naBordaDaRolagem(no) && inteiro > 0 && (largura < 40 || maxOf(altura, inteiro) < 44)) {
            val nome =
                no.config.getOrNull(SemanticsProperties.ContentDescription)
                    ?: no.config.getOrNull(SemanticsProperties.Text)
            defeitos += "alvo pequeno (${largura.toInt()}x${altura.toInt()}): $nome"
        }
    }
    no.children.forEach { visitar(it, defeitos) }
}

/** Um botão cortado pela borda da rolagem aparece inteiro ao arrastar. */
private fun naBordaDaRolagem(no: SemanticsNode): Boolean {
    val toque = no.touchBoundsInRoot
    fun janela(eixo: SemanticsPropertyKey<ScrollAxisRange>) =
        generateSequence(no.parent) { it.parent }
            .firstOrNull { it.config.getOrNull(eixo) != null }
            ?.boundsInRoot
    val vertical = janela(SemanticsProperties.VerticalScrollAxisRange)
    val horizontal = janela(SemanticsProperties.HorizontalScrollAxisRange)
    return vertical != null &&
        (toque.top <= vertical.top + 1 || toque.bottom >= vertical.bottom - 1) ||
        horizontal != null &&
            (toque.left <= horizontal.left + 1 || toque.right >= horizontal.right - 1)
}

/** Compara as linhas com o espaço ocupado. `hasVisualOverflow` acusa até texto que cabe. */
private fun cortado(texto: TextLayoutResult): Boolean {
    val paragrafo = texto.multiParagraph
    return paragrafo.didExceedMaxLines ||
        paragrafo.height > texto.size.height + 1 ||
        (0 until texto.lineCount).any {
            texto.isLineEllipsized(it) ||
                texto.getLineRight(it) - texto.getLineLeft(it) > texto.size.width + 1
        }
}
