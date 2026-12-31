package com.fksoftwares.focaai.adapter.`in`.ui.tour

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Estrutura
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoDeTexto
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoPrincipal
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoSuave
import com.fksoftwares.focaai.adapter.`in`.ui.componente.LocalDemonstracao
import com.fksoftwares.focaai.adapter.`in`.ui.tela.OpcoesDeCriar
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.configuration.Demonstracao
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.shared.Titulo
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa
import java.time.LocalDate

fun planoDeExemplo() =
    PlanoDeTarefa(
        Titulo("Comprar cordas"),
        LocalDate.now(),
        null,
        0,
        Prioridade.NORMAL,
        emptyList(),
        ModoDeAviso.SILENCIO,
    )

/**
 * O app se demonstra: as telas são as reais, ligadas a dados de exemplo em memória. Com leitor de
 * tela ativo, nada avança sozinho.
 */
@Composable
fun TourTela(aoSair: () -> Unit) {
    val contexto = LocalContext.current
    val ambiente = remember {
        Ambiente(Demonstracao.montar(LocalDate.now()), Runnable::run, Runnable::run)
    }
    val navegador = remember { Navegador() }
    val palco = remember { Palco(sozinho = !comLeitorDeTela(contexto)) }
    val alvos = remember { mutableStateMapOf<String, Rect>() }
    BackHandler(onBack = aoSair)
    LaunchedEffect(Unit) { encenar(palco, ambiente, navegador) }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalAlvos provides alvos, LocalDemonstracao provides true) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
                Estrutura(ambiente, navegador, palco.digitado)
                if (navegador.criando) FolhaNoCorpo()
            }
        }
        Cortina(palco.alvo?.let { alvos[it] }, palco.tocando)
        if (palco.terminou) Fim(aoSair) else Legenda(palco, palco.alvo?.let { alvos[it] }, aoSair)
    }
}

private fun comLeitorDeTela(contexto: Context): Boolean {
    val acessibilidade =
        contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    return acessibilidade.isEnabled && acessibilidade.isTouchExplorationEnabled
}

/** A folha de criar desenhada na própria página, para o tour conseguir apontar para ela. */
@Composable
private fun FolhaNoCorpo() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Box(Modifier.padding(top = 24.dp)) { OpcoesDeCriar {} }
        }
    }
}

/** Escurece tudo menos a peça apontada e mostra a mão tocando nela. */
@Composable
private fun Cortina(alvo: Rect?, tocando: Boolean) {
    val area by animateRectAsState(alvo?.inflate(16f) ?: Rect.Zero, label = "foco do tour")
    val pressao by animateFloatAsState(if (tocando) 0.78f else 1f, label = "toque")
    val anel = cores.destaque.fundo
    Canvas(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
    ) {
        drawRect(Color(0xFF0E1833).copy(alpha = 0.62f))
        if (alvo == null) return@Canvas
        val canto = CornerRadius(24.dp.toPx())
        drawRoundRect(Color.Black, area.topLeft, area.size, canto, blendMode = BlendMode.Clear)
        drawRoundRect(anel, area.topLeft, area.size, canto, style = Stroke(4.dp.toPx()))
    }
    if (alvo == null) return
    val metade = with(LocalDensity.current) { 14.dp.toPx() }
    val ponto = mao(area)
    Icon(
        Icons.Rounded.TouchApp,
        null,
        Modifier.offset { IntOffset((ponto.x - metade).toInt(), (ponto.y - metade).toInt()) }
            .size(56.dp)
            .scale(pressao)
            .shadow(if (tocando) 0.dp else 6.dp, CircleShape),
        tint = Color.White,
    )
}

/** Em peças grandes a mão fica no canto, para não cobrir o que está sendo mostrado. */
private fun mao(area: Rect): Offset =
    if (area.height > 420f) Offset(area.right - 130f, area.top + area.height * 0.7f)
    else area.center

@Composable
private fun Legenda(palco: Palco, alvo: Rect?, aoSair: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        val alturaTotal = with(LocalDensity.current) { maxHeight.toPx() }
        val emCima = alvo != null && alvo.center.y > alturaTotal / 2
        Surface(
            Modifier.fillMaxWidth()
                .align(if (emCima) Alignment.TopCenter else Alignment.BottomCenter),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 8.dp,
        ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Progresso(palco.cena)
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text(palco.titulo, style = MaterialTheme.typography.titleLarge)
                    Text(palco.texto, style = MaterialTheme.typography.bodyLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BotaoDeTexto("Sair do tour", aoTocar = aoSair)
                    Box(Modifier.weight(1f))
                    IconButton({ palco.pausado = !palco.pausado }) {
                        Icon(
                            if (palco.pausado) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            if (palco.pausado) "Continuar o tour" else "Pausar o tour",
                        )
                    }
                    BotaoSuave("Avançar", aoTocar = palco::avancar)
                }
            }
        }
    }
}

@Composable
private fun Progresso(cena: Int) {
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = "Cena ${cena + 1} de $CENAS" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(CENAS) {
            Surface(
                Modifier.weight(1f).height(6.dp),
                shape = CircleShape,
                color =
                    if (it <= cena) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {}
        }
    }
}

@Composable
private fun Fim(aoSair: () -> Unit) {
    Box(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Agora é com você", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Nada do exemplo ficou salvo. Seu app começa vazio.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "Você pode rever o tour em Ajustes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotaoPrincipal("Começar a usar", Modifier.fillMaxWidth(), aoTocar = aoSair)
            }
        }
    }
}
