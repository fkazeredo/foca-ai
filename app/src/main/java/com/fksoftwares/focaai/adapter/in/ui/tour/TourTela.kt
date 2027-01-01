package com.fksoftwares.focaai.adapter.`in`.ui.tour

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Estrutura
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Apoio
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoDeTexto
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoPrincipal
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoSuave
import com.fksoftwares.focaai.adapter.`in`.ui.componente.LocalDemonstracao
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.configuration.Demonstracao
import com.fksoftwares.focaai.configuration.FocaAiApplication
import java.time.LocalDate

/**
 * O app se demonstra: as telas são as reais, ligadas a dados de exemplo em memória. Nada anda
 * sozinho. Quem está lendo avança, volta ou sai quando quiser.
 */
@Composable
fun TourTela(aoSair: () -> Unit) {
    var indice by rememberSaveable { mutableIntStateOf(0) }
    val voltar: () -> Unit = { if (indice == 0) aoSair() else indice-- }
    val passo = Passos.getOrNull(indice)
    val quadro = (passo ?: Passos.last()).quadro
    val alvos = remember(quadro) { mutableStateMapOf<String, Rect>() }
    val alvo = passo?.let { alvos[it.alvo] }
    BackHandler(onBack = voltar)
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalAlvos provides alvos,
            LocalDemonstracao provides true,
            LocalOnBackPressedDispatcherOwner provides semVoltar(),
        ) {
            Box(Modifier.fillMaxSize().clearAndSetSemantics {}) { key(quadro) { Cenario(quadro) } }
        }
        Cortina(alvo)
        if (passo == null) Fim(voltar, aoSair)
        else Legenda(indice, passo, alvo, voltar, { indice++ }, aoSair)
    }
}

/** As telas de exemplo não disputam o gesto de voltar com a demonstração. */
@Composable
private fun semVoltar(): OnBackPressedDispatcherOwner {
    val dono = LocalLifecycleOwner.current
    return remember(dono) {
        object : OnBackPressedDispatcherOwner {
            override val lifecycle = dono.lifecycle
            override val onBackPressedDispatcher = OnBackPressedDispatcher()
        }
    }
}

@Composable
private fun Cenario(quadro: Quadro) {
    val anotacao = t(R.string.ligar_para_o_caio)
    val contexto = LocalContext.current
    val casos = remember {
        val idioma = FocaAiApplication.idioma(contexto)
        Demonstracao.montar(LocalDate.now(), quadro.momento, anotacao, idioma)
    }
    val ambiente = remember { Ambiente(casos, Runnable::run, Runnable::run) }
    val navegador = remember {
        Navegador().apply {
            if (quadro.rota == COMECAR_A_PROXIMA) {
                val item = casos.hoje.consultar().proximaAcao().get().item()
                ir("$COMECAR_A_PROXIMA/${item.id()}/${item.dia()}")
            } else ir(quadro.rota)
        }
    }
    Estrutura(ambiente, navegador, anotacao.takeIf { quadro.escrito })
}

/** Escurece tudo menos a peça apontada e põe a mão nela. */
@Composable
private fun Cortina(alvo: Rect?) {
    val area by animateRectAsState(alvo?.inflate(16f) ?: Rect.Zero, label = "peça apontada")
    val anel = cores.destaque.fundo
    Canvas(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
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
            .shadow(6.dp, CircleShape)
            .testTag("mao"),
        tint = Color.White,
    )
}

/** Em peças grandes a mão fica no canto, para não cobrir o que está sendo mostrado. */
private fun mao(area: Rect): Offset =
    if (area.height > 420f) Offset(area.right - 130f, area.top + area.height * 0.7f)
    else area.center

@Composable
private fun Legenda(
    indice: Int,
    passo: Passo,
    alvo: Rect?,
    aoVoltar: () -> Unit,
    aoAvancar: () -> Unit,
    aoSair: () -> Unit,
) {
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
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Apoio(t(R.string.passo_x_de_x, indice + 1, Passos.size), Modifier.weight(1f))
                    BotaoDeTexto(t(R.string.sair), aoTocar = aoSair)
                }
                Progresso((indice + 1f) / Passos.size)
                Column(
                    Modifier.weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(t(passo.titulo), style = MaterialTheme.typography.titleLarge)
                    Text(t(passo.texto), style = MaterialTheme.typography.bodyLarge)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (indice > 0)
                        BotaoSuave(t(R.string.voltar), Modifier.weight(1f), aoTocar = aoVoltar)
                    BotaoPrincipal(t(R.string.avancar), Modifier.weight(1f), aoTocar = aoAvancar)
                }
            }
        }
    }
}

@Composable
private fun Progresso(fracao: Float) {
    Surface(
        Modifier.fillMaxWidth().height(6.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box(contentAlignment = Alignment.CenterStart) {
            Surface(
                Modifier.fillMaxWidth(fracao).fillMaxHeight(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
            ) {}
        }
    }
}

@Composable
private fun Fim(aoVoltar: () -> Unit, aoSair: () -> Unit) {
    Box(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(t(R.string.agora_e_com_voce), style = MaterialTheme.typography.headlineMedium)
                Text(
                    t(R.string.nada_do_exemplo_ficou_no_seu),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Apoio(t(R.string.a_demonstracao_e_o_manual_ficam))
                BotaoPrincipal(t(R.string.concluir), Modifier.fillMaxWidth(), aoTocar = aoSair)
                BotaoSuave(t(R.string.voltar), Modifier.fillMaxWidth(), aoTocar = aoVoltar)
            }
        }
    }
}
