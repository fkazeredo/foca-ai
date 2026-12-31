package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.EstadoDoFoco
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco
import kotlinx.coroutines.delay

/** Abre sozinha quando uma tarefa começa. O tempo se ajusta aqui mesmo. */
@Composable
fun FocoTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.foco.carregar()
        onPauseOrDispose {}
    }
    val estado = ambiente.foco.estado().observar() ?: return
    val sessao = estado.sessao
    PaginaInterna(if (sessao?.descanso() == true) "Descanso" else "Foco", navegador::voltar) {
        if (sessao == null) SemSessao(navegador)
        else EmFoco(ambiente, navegador, estado, sessao)
    }
}

@Composable
private fun SemSessao(navegador: Navegador) {
    Text("Nada em andamento", style = MaterialTheme.typography.headlineSmall)
    Apoio("O foco começa quando você toca em Começar em uma tarefa.")
    BotaoPrincipal("Ver minhas tarefas", Modifier.fillMaxWidth()) { navegador.aba("tudo") }
}

private const val MEU = "MEU"

@Composable
private fun EmFoco(
    ambiente: Ambiente,
    navegador: Navegador,
    estado: EstadoDoFoco,
    sessao: SessaoDeFoco,
) {
    var agora by remember(sessao) { mutableStateOf(ambiente.foco.agora()) }
    var anotando by rememberSaveable { mutableStateOf(false) }
    var encerrando by rememberSaveable { mutableStateOf(false) }
    var ajustando by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(sessao) {
        while (true) {
            agora = ambiente.foco.agora()
            delay(250)
        }
    }
    val item = estado.item
    Text(
        sessao.titulo(),
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
    )
    Apoio(resumo(sessao))
    if (!sessao.descanso() && item != null) {
        val pista = item.item().pista(item.dia())
        if (pista.isNotEmpty()) Apoio("Você parou em: $pista")
    }
    Mostrador(sessao, sessao.decorrido(agora), sessao.restante(agora))
    if (sessao.acabou(agora)) FimDoBloco(ambiente, sessao) { encerrando = true }
    else Controles(ambiente, sessao) { encerrando = true }
    if (!sessao.descanso()) {
        ConviteParaAnotar { anotando = true }
        if (item != null) {
            Etapas(item) { ambiente.foco.alternarEtapa(item, it) }
            BotaoSuave("Terminei", Modifier.fillMaxWidth()) {
                ambiente.foco.terminar(item) { navegador.aba("hoje") }
            }
        }
        BotaoDeTexto("Ajustar o tempo") { ajustando = !ajustando }
        if (ajustando)
            Metodos(sessao.metodo()) {
                ajustando = false
                ambiente.foco.trocarMetodo(it)
            }
        estado.proximo?.let { Apoio("Depois: ${it.titulo()}, às ${it.comeca().get().hora()}.") }
    }
    if (anotando) DialogoDeAnotar(ambiente) { anotando = false }
    if (encerrando) DialogoDeEncerrar(ambiente, navegador, sessao) { encerrando = false }
}

@Composable
private fun Metodos(atual: MetodoDeFoco, aoEscolher: (MetodoDeFoco) -> Unit) {
    var meu by rememberSaveable { mutableStateOf(false) }
    Opcoes(
        MetodoDeFoco.PRONTOS.map { it.codigo() to it.nome() } + (MEU to "Meu tempo"),
        if (meu || atual.codigo().startsWith(MEU)) MEU else atual.codigo(),
    ) {
        if (it == MEU) meu = true else aoEscolher(MetodoDeFoco.de(it))
    }
    Apoio(descricao(atual))
    if (meu)
        DialogoDeMinutos("Quanto tempo de foco?", 30, listOf(10, 20, 30, 40, 60), { meu = false }) {
            meu = false
            aoEscolher(MetodoDeFoco.personalizado(it.coerceIn(1, 240), 5))
        }
}

private fun descricao(metodo: MetodoDeFoco): String =
    when (metodo.codigo()) {
        "FLOWTIME" -> "Pare quando sentir que precisa. A pausa acompanha o tempo que você fez."
        "LIVRE" -> "Só conta o tempo, sem limite."
        "POMODORO" -> "25 min de foco e 5 de pausa. A cada quatro blocos, a pausa é de 15."
        else -> "${metodo.minutos()} min de foco e ${metodo.pausa()} de pausa."
    }

private fun resumo(sessao: SessaoDeFoco): String {
    val bloco =
        if (sessao.metodo().temCiclos()) "Bloco ${(sessao.bloco() - 1) % 4 + 1} de 4"
        else sessao.metodo().nome()
    val fim = sessao.terminaEm().map { ", termina às ${it.hora()}" }.orElse("")
    return bloco + fim
}

@Composable
private fun Mostrador(sessao: SessaoDeFoco, decorrido: Long, restante: Long) {
    val principal = MaterialTheme.colorScheme.primary
    val trilho = MaterialTheme.colorScheme.surfaceContainerHighest
    val total = decorrido + restante
    val fracao = if (!sessao.temLimite() || total == 0L) 1f else restante / total.toFloat()
    val texto = contagem(if (sessao.temLimite()) restante else decorrido)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.widthIn(max = 292.dp).fillMaxWidth(0.84f).aspectRatio(1f).alvo("cronometro"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val grossura = 20.dp.toPx()
                val area = Size(size.width - grossura, size.height - grossura)
                val canto = Offset(grossura / 2, grossura / 2)
                val traco = Stroke(grossura, cap = StrokeCap.Round)
                drawArc(trilho, 0f, 360f, false, canto, area, style = traco)
                drawArc(principal, -90f, 360f * fracao, false, canto, area, style = traco)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    texto,
                    style =
                        if (texto.length > 5) MaterialTheme.typography.displayMedium
                        else MaterialTheme.typography.displayLarge,
                    maxLines = 1,
                )
                Apoio(
                    when {
                        sessao.pausada() -> "pausado"
                        sessao.temLimite() -> "restantes"
                        else -> "de foco"
                    }
                )
            }
        }
    }
}

@Composable
private fun Controles(ambiente: Ambiente, sessao: SessaoDeFoco, aoEncerrar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!sessao.descanso())
            FilledTonalIconButton(
                ambiente.foco::descansar,
                Modifier.size(64.dp),
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        cores.rotina.fundo,
                        cores.rotina.texto,
                    ),
            ) {
                Icon(Icons.Rounded.Check, "Terminar o bloco e descansar")
            }
        Button(
            { if (sessao.pausada()) ambiente.foco.continuar() else ambiente.foco.pausar() },
            Modifier.heightIn(min = 76.dp).widthIn(min = 148.dp),
        ) {
            Icon(
                if (sessao.pausada()) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                null,
                Modifier.padding(end = 8.dp),
            )
            Text(
                if (sessao.pausada()) "Continuar" else "Pausar",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        FilledTonalIconButton(aoEncerrar, Modifier.size(64.dp)) {
            Icon(Icons.Rounded.Stop, "Encerrar")
        }
    }
}

@Composable
private fun FimDoBloco(ambiente: Ambiente, sessao: SessaoDeFoco, aoEncerrar: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sessao.descanso())
            BotaoPrincipal("Começar outro bloco", Modifier.fillMaxWidth()) {
                ambiente.foco.proximoBloco()
            }
        else
            BotaoPrincipal("Descansar", Modifier.fillMaxWidth()) { ambiente.foco.descansar() }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoSuave("Mais 5 min", Modifier.weight(1f)) { ambiente.foco.estender(5) }
            BotaoSuave("Parar por aqui", Modifier.weight(1f), aoTocar = aoEncerrar)
        }
    }
}

@Composable
private fun ConviteParaAnotar(aoTocar: () -> Unit) {
    Destaque(Modifier.alvo("anotar-no-foco")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Lembrou de outra coisa?", style = MaterialTheme.typography.titleMedium)
                Text("Anote e volte. O relógio não para.", style = MaterialTheme.typography.bodyMedium)
            }
            FilledIconButton(
                aoTocar,
                Modifier.size(52.dp),
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        cores.destaque.texto,
                        cores.destaque.fundo,
                    ),
            ) {
                Icon(Icons.Rounded.Edit, "Anotar")
            }
        }
    }
}

@Composable
private fun DialogoDeAnotar(ambiente: Ambiente, aoFechar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    fun guardar() {
        if (texto.isNotBlank()) ambiente.foco.anotar(texto)
        aoFechar()
    }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Anotar para depois") },
        text = {
            CampoDeTexto(texto, "O que você lembrou?", ditado = true, aoTerminar = ::guardar) {
                texto = it
            }
        },
        confirmButton = { BotaoDeTexto("Guardar e voltar", aoTocar = ::guardar) },
        dismissButton = { BotaoDeTexto("Cancelar", aoTocar = aoFechar) },
    )
}

@Composable
private fun DialogoDeEncerrar(
    ambiente: Ambiente,
    navegador: Navegador,
    sessao: SessaoDeFoco,
    aoFechar: () -> Unit,
) {
    var pista by rememberSaveable { mutableStateOf("") }
    val temItem = sessao.alvo().item().isPresent && !sessao.descanso()
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Parar por aqui?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Apoio("O tempo entra no histórico.")
                if (temItem)
                    CampoDeTexto(pista, "Onde você parou? (opcional)", ditado = true) { pista = it }
            }
        },
        confirmButton = {
            BotaoDeTexto("Parar e guardar") {
                aoFechar()
                ambiente.foco.encerrar(pista) { navegador.aba("hoje") }
            }
        },
        dismissButton = {
            Row {
                BotaoDeTexto("Descartar", perigo = true) {
                    aoFechar()
                    ambiente.foco.descartar()
                }
                BotaoDeTexto("Continuar", aoTocar = aoFechar)
            }
        },
    )
}
